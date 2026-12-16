package com.davidparry.factory.adapter.agent;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.ai.tool.ToolCallback;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.converter.StructuredOutputConverter;

import com.davidparry.factory.adapter.llm.FinishReasons;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ContextPlan;
import com.davidparry.factory.domain.agent.ContextRequest;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.LongTermCandidates;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.PromptScreen;

/**
 * Builds one agent's calls: the memory that fits a model's budget, then the request carrying the
 * tool context and the {@link CallTrace}. A typed reply goes through Spring AI's structured output:
 * the format instructions, or the schema sent to the provider when the model's profile allows it,
 * and the validation advisor, which asks the model to fix an invalid reply up to three times.
 */
final class AgentRequests<O> {

    private final AgentSpec<?, O> spec;

    private final MemoryStore memory;

    private final LongTermMemory longTerm;

    private final StructuredOutputConverter<O> converter;

    private final AgentObserver observer;

    private final SpecTools specTools;

    private final PromptScreen screen;

    /** {@code converter} is {@code null} for an agent that answers in text. */
    AgentRequests(AgentSpec<?, O> spec, MemoryStore memory, LongTermMemory longTerm,
            StructuredOutputConverter<O> converter, AgentObserver observer) {
        this(spec, memory, longTerm, converter, observer, SpecTools.NONE, new PromptScreen());
    }

    /**
     * {@code specTools} are the catalog tools of this work's checkouts, for the catalog agent, and
     * {@code screen} reads each of their results before the model does.
     */
    AgentRequests(AgentSpec<?, O> spec, MemoryStore memory, LongTermMemory longTerm,
            StructuredOutputConverter<O> converter, AgentObserver observer, SpecTools specTools,
            PromptScreen screen) {
        this.spec = Objects.requireNonNull(spec, "spec");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.longTerm = Objects.requireNonNull(longTerm, "longTerm");
        this.converter = converter;
        this.observer = Objects.requireNonNull(observer, "observer");
        this.specTools = Objects.requireNonNull(specTools, "specTools");
        this.screen = Objects.requireNonNull(screen, "screen");
    }

    /** What fits {@code candidate}'s budget, keeping the {@code prior} selection while its memories are unchanged. */
    ContextPlan plan(ModelCandidate candidate, String taskInput, AgentSession session, ContextSelection prior,
            String priorFingerprint) {
        ContextRequest request = ContextRequest.of(this.spec.id(), taskInput, this.spec.reads(), this.memory,
                session.workId(), candidate.budget()).withBoardTools(this.spec.tools().contains(BoardTools.ID));
        if (this.spec.longTerm() != null) {
            request = request.withExtra(LongTermCandidates.of(
                    this.longTerm.eager(this.spec.longTerm(), session.contexts()), candidate.estimator()));
        }
        request = request.withPrior(prior, priorFingerprint);
        AttemptContext attempt = session.attempt();
        if (attempt != null) {
            request = request.withRetryNote(attempt.retryNote());
        }
        return candidate.planner().plan(request);
    }

    /** The final reply, and for a typed agent what Spring AI converted it to; no value for a text agent. */
    ResponseEntity<ChatResponse, O> send(ModelCandidate candidate, String user, AgentSession session,
            CallTrace trace) {
        ChatClient.ChatClientRequestSpec request = candidate.client().prompt().user(user);
        List<ToolCallback> extra = this.specTools.forAgent(this.spec.id(), session.workId());
        if (!extra.isEmpty()) {
            request.toolCallbacks(extra.stream().map(tool -> screened(tool, candidate.modelName())).toList());
        }
        PreparedCall prepared = prepare(session, trace);
        request.advisors(advisors -> prepared.advisorContext().forEach(advisors::param));
        request.toolContext(prepared.toolContext());
        ResponseEntity<ChatResponse, O> answer;
        if (this.converter == null) {
            answer = new ResponseEntity<>(request.call().chatResponse(), null);
        }
        else {
            boolean nativeOutput = candidate.model() != null && candidate.model().profile().nativeStructuredOutput();
            answer = request.call().responseEntity(this.converter, output -> {
                output.validateSchema();
                if (nativeOutput) {
                    output.useProviderStructuredOutput();
                }
            });
        }
        finishReason(answer.response()).flatMap(FinishReasons::toolLoop).ifPresent(failure -> {
            throw trace.fail(failure);
        });
        return answer;
    }

    /**
     * One ledger for this attempt, shared by the advisor context and the tool context. {@code trace}
     * may be null only for a caller that inspects the maps and does not send the request.
     */
    PreparedCall prepare(AgentSession session, CallTrace trace) {
        ToolCallLedger ledger = new ToolCallLedger();
        Map<String, Object> advisorContext = new LinkedHashMap<>();
        advisorContext.put(CallTrace.KEY, trace);
        advisorContext.put(ToolCallLedger.KEY, ledger);
        Map<String, Object> toolContext = new HashMap<>();
        toolContext.put(BoardTools.WORK_KEY, session.workId().value());
        if (!this.spec.tools().isEmpty()) {
            toolContext.putAll(BoardTools.context(session.workId(),
                    this.spec.reads().stream().map(MemoryRead::slice).toList()));
            if (this.spec.longTerm() != null && this.spec.longTerm().searchTool()) {
                toolContext.putAll(MemorySearchTools.context(session.contexts(), this.spec.longTerm()));
            }
        }
        AttemptContext attempt = session.attempt();
        toolContext.put(FactoryMcpMetaConverter.AGENT, this.spec.id().value());
        toolContext.put(McpCallLedger.KEY, new McpCallLedger(this.spec.id(),
                attempt == null ? null : attempt.report(), this.observer));
        toolContext.put(ToolCallLedger.KEY, ledger);
        return new PreparedCall(ledger, toolContext, advisorContext);
    }

    record PreparedCall(ToolCallLedger ledger, Map<String, Object> toolContext, Map<String, Object> advisorContext) {
    }

    private ToolCallback screened(ToolCallback tool, String model) {
        String name = tool.getToolDefinition().name();
        return new ScreenedToolCallback(tool, this.screen,
                reason -> this.observer.toolRefused(this.spec.id(), model, name, reason));
    }

    /** The tool loop answers a spent call limit itself, so that reply never passes the call guard. */
    private static Optional<String> finishReason(ChatResponse response) {
        Generation result = response == null ? null : response.getResult();
        return result == null ? Optional.empty() : Optional.ofNullable(result.getMetadata().getFinishReason());
    }
}
