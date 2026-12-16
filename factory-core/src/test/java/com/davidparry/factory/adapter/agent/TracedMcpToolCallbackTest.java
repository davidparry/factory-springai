package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.RecordingAgentObserver;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A traced MCP call is refused before the tool runs when the agent does not match. */
class TracedMcpToolCallbackTest {

    private final FactoryMcpMetaConverter converter = new FactoryMcpMetaConverter();

    private final AgentId agent = new AgentId("readiness");

    private final AttemptReport report = new AttemptReport();

    private final RecordingAgentObserver observer = new RecordingAgentObserver();

    /**
     * A call naming the agent of its {@link McpCallLedger} reaches the tool, counts as matched on
     * the attempt, and is logged with its agent, tool, outcome and call id but not its arguments.
     */
    @Test
    void aMatchingAgentIsTracedAndTheArgumentsStayOutOfTheLog() {
        StubTool tool = new StubTool();
        ListAppender<ILoggingEvent> logs = logs();
        ToolContext context = context(this.agent, "secret-argument");

        String result = callback(tool).call("{\"q\":\"secret-argument\"}", context);

        assertThat(result).isEqualTo("ok");
        assertThat(tool.calls).isEqualTo(1);
        assertThat(this.report.mcpCalls()).isEqualTo(1);
        assertThat(this.report.mcpMatched()).isEqualTo(1);
        assertThat(this.report.mcpVerified()).isTrue();
        assertThat(this.observer.mcpCalls()).containsExactly("readiness/lookup/traced");
        assertThat(this.observer.mcpTimes()).containsExactly("readiness/lookup/traced");
        Map<String, Object> meta = this.converter.convert(tool.seen);
        assertThat(meta).containsOnlyKeys(FactoryMcpMetaConverter.AGENT, FactoryMcpMetaConverter.CALL);
        assertThat(meta).containsEntry(FactoryMcpMetaConverter.AGENT, "readiness");
        assertThat(logs.list).singleElement().satisfies(event -> {
            assertThat(event.getFormattedMessage()).contains("agent=readiness", "tool=lookup", "outcome=traced",
                    "call=" + meta.get(FactoryMcpMetaConverter.CALL));
            assertThat(event.getFormattedMessage()).doesNotContain("secret-argument");
        });
    }

    @Test
    void aDifferentAgentIsRefusedBeforeTheToolRuns() {
        StubTool tool = new StubTool();
        Map<String, Object> context = new HashMap<>(context(this.agent, "work-1").getContext());
        context.put(FactoryMcpMetaConverter.AGENT, "design.components");

        assertThatThrownBy(() -> callback(tool).call("{}", new ToolContext(context)))
                .isInstanceOf(StepFailureException.class);

        assertThat(tool.calls).isZero();
        assertThat(this.report.mcpCalls()).isEqualTo(1);
        assertThat(this.report.mcpMatched()).isZero();
        assertThat(this.report.mcpVerified()).isFalse();
        assertThat(this.observer.mcpCalls()).containsExactly("readiness/lookup/unverified");
        assertThat(this.observer.mcpTimes()).as("a refused call never reached the server").isEmpty();
        assertThat(this.observer.violations()).containsExactly("readiness/" + ReasonCode.MCP_UNVERIFIED.code());
    }

    @Test
    void aRefusedCallIsNotHandedBackToTheModel() {
        StubTool tool = new StubTool();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWithToolCall("lookup", "{\"q\":\"secret\"}");
        ChatClient client = ChatClient.builder(model)
                .defaultToolCallbacks(new TracedMcpToolCallback(tool, this.converter))
                .build();
        Map<String, Object> context = new HashMap<>();
        context.put(FactoryMcpMetaConverter.AGENT, "design.components");
        context.put(McpCallLedger.KEY, new McpCallLedger(this.agent, this.report, this.observer));

        assertThatThrownBy(() -> client.prompt().user("go").toolContext(context).call().content())
                .isInstanceOf(StepFailureException.class);

        assertThat(tool.calls).isZero();
        assertThat(model.callCount()).isEqualTo(1);
        assertThat(model.recordedPrompts()).hasSize(1);
    }

    @Test
    void aMissingAgentIsRefusedBeforeTheToolRuns() {
        StubTool tool = new StubTool();

        assertThatThrownBy(() -> callback(tool).call("{}", null)).isInstanceOf(StepFailureException.class);
        assertThatThrownBy(() -> callback(tool).call("{}")).isInstanceOfSatisfying(StepFailureException.class,
                refused -> assertThat(refused.failure().is(ReasonCode.MCP_UNVERIFIED)).isTrue());

        assertThat(tool.calls).isZero();
        assertThat(this.report.mcpCalls()).isZero();
    }

    @Test
    void aCallOutsideAStepIsTracedWithNoAttemptToCount() {
        StubTool tool = new StubTool();
        Map<String, Object> context = new HashMap<>();
        context.put(FactoryMcpMetaConverter.AGENT, this.agent.value());
        context.put(McpCallLedger.KEY, new McpCallLedger(this.agent, null, this.observer));

        assertThat(callback(tool).call("{}", new ToolContext(context))).isEqualTo("ok");

        assertThat(this.observer.mcpCalls()).containsExactly("readiness/lookup/traced");
        assertThat(this.report.mcpCalls()).isZero();
    }

    @Test
    void anAgentWithOnlyAnMcpToolStampsTheRunningAgent() {
        StubTool tool = new StubTool();
        RecordingAgentObserver heard = new RecordingAgentObserver();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWithToolCall("lookup", "{\"q\":\"secret\"}")
                .respondsWith("{\"status\":\"READY\",\"confidence\":0.9}");
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));
        AgentSpec<String, Verdict> spec = AgentSpec.of(new AgentId("probe"), String.class, Verdict.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input)
                .build();
        ChatClient client = ChatClient.builder(model).defaultSystem(spec.composedSystemPrompt())
                .defaultAdvisors(new CallGuardAdvisor(OfflineProviders.of(ModelProvider.ANTHROPIC)))
                .defaultToolCallbacks(new TracedMcpToolCallback(tool, this.converter))
                .build();
        ModelProfile profile = ModelProfile.builder("probe-model").contextWindow(262144).maxOutputTokens(32768).build();
        ResolvedModel resolved = new ResolvedModel(ModelRole.DECISION, ModelProvider.ANTHROPIC, "probe-model", profile,
                1024, 0.0, null);
        PackAgent<String, Verdict> agent = new PackAgent<>(spec,
                List.of(TestAgents.candidate(resolved, client, ContextBudget.unbounded())),
                new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(), JsonFixtures.MAPPER,
                TestAgents.runtime(heard));

        agent.run("are we ready?", new AgentSession(new WorkId("work-1")).withAttempt(attempt));

        assertThat(tool.calls).isEqualTo(1);
        assertThat(tool.seen.getContext()).containsEntry(FactoryMcpMetaConverter.AGENT, "probe");
        assertThat(tool.seen.getContext()).containsEntry(BoardTools.WORK_KEY, "work-1");
        assertThat(this.converter.convert(tool.seen)).containsOnlyKeys(FactoryMcpMetaConverter.AGENT,
                FactoryMcpMetaConverter.CALL);
        assertThat(attempt.report().mcpCalls()).isEqualTo(1);
        assertThat(attempt.report().mcpVerified()).isTrue();
        assertThat(heard.mcpCalls()).containsExactly("probe/lookup/traced");
    }

    /**
     * A server call that throws is reported with the {@link McpCallOutcome} {@code failed}, raises
     * no violation and leaves the attempt verified.
     */
    @Test
    void aServerFailureIsCountedAsTracedAndFailed() {
        StubTool tool = new StubTool();
        tool.error = new IllegalStateException("server down");

        assertThatThrownBy(() -> callback(tool).call("{}", context(this.agent, "work-1")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(tool.calls).isEqualTo(1);
        assertThat(this.report.mcpVerified()).isTrue();
        assertThat(this.observer.mcpCalls()).containsExactly("readiness/lookup/failed");
        assertThat(this.observer.mcpTimes()).containsExactly("readiness/lookup/failed");
        assertThat(this.observer.violations()).isEmpty();
    }

    private TracedMcpToolCallback callback(StubTool tool) {
        return new TracedMcpToolCallback(tool, this.converter);
    }

    private ToolContext context(AgentId running, String workId) {
        Map<String, Object> context = new HashMap<>();
        context.put(FactoryMcpMetaConverter.AGENT, running.value());
        context.put(BoardTools.WORK_KEY, workId);
        context.put(McpCallLedger.KEY,
                new McpCallLedger(running, this.report, AgentObserver.all(java.util.List.of(this.observer))));
        return new ToolContext(context);
    }

    private static ListAppender<ILoggingEvent> logs() {
        Logger logger = (Logger) LoggerFactory.getLogger(TracedMcpToolCallback.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        return appender;
    }

    private record Verdict(String status, double confidence) {
    }

    private static final class StubTool implements ToolCallback {

        private int calls;

        private ToolContext seen;

        private RuntimeException error;

        @Override
        public ToolDefinition getToolDefinition() {
            return ToolDefinition.builder().name("lookup").description("Look up").inputSchema("{}").build();
        }

        @Override
        public String call(String toolInput) {
            return this.call(toolInput, null);
        }

        @Override
        public String call(String toolInput, ToolContext toolContext) {
            this.calls++;
            this.seen = toolContext;
            if (this.error != null) {
                throw this.error;
            }
            return "ok";
        }
    }
}
