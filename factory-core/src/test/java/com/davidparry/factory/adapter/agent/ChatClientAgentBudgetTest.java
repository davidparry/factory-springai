package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;

import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.model.tool.DefaultToolCallingManager;
import org.springframework.ai.model.tool.StructuredOutputChatOptions;
import org.springframework.ai.model.tool.ToolCallLimitBehavior;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import tools.jackson.databind.JsonNode;

import com.davidparry.factory.adapter.llm.ModelGate;
import com.davidparry.factory.adapter.llm.ModelLimitsException;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.ReadPriority;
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

/**
 * The call guard and output checks, run through a real {@link ChatClient} against a scripted
 * model so the advisor chain, the tool loop and Spring AI's schema repairs are the real ones.
 */
class ChatClientAgentBudgetTest {

    private static final String VALID = "{\"status\":\"READY\",\"confidence\":0.9}";

    private final RecordingAgentObserver observer = new RecordingAgentObserver();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final AgentSession session = new AgentSession(new WorkId("work-1"));

    @Test
    void aRequestLargerThanThePromptCeilingIsRefusedBeforeTheModelIsCalled() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(VALID);
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, new ContextBudget(300, 0, 100));

        assertThatThrownBy(() -> agent.run("requirement ".repeat(500), this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
                    assertThat(ex.failure().reason()).isEqualTo("context-budget");
                    assertThat(ex.getMessage()).doesNotContain("requirement");
                });
        assertThat(model.callCount()).isZero();
        assertThat(this.observer.violations()).containsExactly("probe/context-budget");
    }

    @Test
    void aRunThatCannotAffordTheCallIsRefused() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(VALID);
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded());

        assertThatThrownBy(() -> agent.run("word ".repeat(200), this.session.withBudget(RunBudget.of(1000).spend(950))))
                .isInstanceOfSatisfying(StepFailureException.class,
                        ex -> assertThat(ex.failure().reason()).isEqualTo("token-budget"));
        assertThat(model.callCount()).isZero();
        assertThat(this.observer.violations()).containsExactly("probe/token-budget");
    }

    /**
     * {@link CallGuardAdvisor} checks the run budget before a schema repair too, so a repair the
     * run cannot afford is refused instead of sent.
     */
    @Test
    void theRunBudgetIsCheckedBeforeEveryCallIncludingSchemaRepairs() {
        ScriptedChatModel model = ScriptedChatModel.scripted()
                .respondsWithUsage("not json", 900, 50)
                .respondsWith(VALID);
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded());

        assertThatThrownBy(() -> agent.run("are we ready?", this.session.withBudget(RunBudget.of(1000))))
                .isInstanceOfSatisfying(StepFailureException.class,
                        ex -> assertThat(ex.failure().reason()).isEqualTo("token-budget"));
        assertThat(model.callCount()).as("the repair was refused, not sent").isEqualTo(1);
    }

    @Test
    void promptTokensReadFromTheCacheCountAgainstTheRunBudget() {
        ScriptedChatModel model = ScriptedChatModel.scripted()
                .respondsWithUsage("not json", 50, 50, 850, 0)
                .respondsWith(VALID);
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded());

        assertThatThrownBy(() -> agent.run("are we ready?", this.session.withBudget(RunBudget.of(1000))))
                .isInstanceOfSatisfying(StepFailureException.class,
                        ex -> assertThat(ex.failure().reason()).isEqualTo("token-budget"));
        assertThat(model.callCount()).as("950 of 1000 spent, most of it from the cache").isEqualTo(1);
    }

    @Test
    void aReplyCutAtTheOutputLimitFailsTheAttemptWithoutRepairs() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWithFinish("{\"status\":\"REA", "max_tokens");
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded());

        assertThatThrownBy(() -> agent.run("are we ready?", this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Semantic.class);
                    assertThat(ex.failure().reason()).isEqualTo("output-truncated");
                });
        assertThat(model.callCount()).isEqualTo(1);
        assertThat(this.observer.violations()).containsExactly("probe/output-truncated");
    }

    @Test
    void anOllamaReplyThatReadFarLessThanWasSentFailsAsTruncated() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWithUsage(VALID, 40, 10);
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.OLLAMA, ContextBudget.unbounded());

        assertThatThrownBy(() -> agent.run("requirement ".repeat(400), this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
                    assertThat(ex.failure().reason()).isEqualTo("context-truncated");
                });
        assertThat(this.observer.violations()).containsExactly("probe/context-truncated");
    }

    @Test
    void otherProvidersReportTheirOwnCountsAndAreNotJudgedOnThem() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWithUsage(VALID, 40, 10);
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded());

        assertThat(agent.run("requirement ".repeat(400), this.session).status()).isEqualTo("READY");
    }

    @Test
    void anInvalidReplyIsRepairedAndTheRepairIsCounted() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("Sure! READY.").respondsWith(VALID);
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded());

        Verdict verdict = agent.run("are we ready?", this.session);

        assertThat(verdict.status()).isEqualTo("READY");
        assertThat(model.callCount()).isEqualTo(2);
        assertThat(model.lastPrompt().getUserMessage().getText()).contains("Output JSON validation failed");
        assertThat(this.observer.repairs()).containsExactly(1);
        assertThat(this.observer.violations()).isEmpty();
    }

    /**
     * Once the three schema repairs are spent, {@link ReplyParser} fails the attempt as
     * {@code schema-invalid}, naming the failing field without quoting the reply.
     */
    @Test
    void whenRepairsRunOutTheFailureNamesTheProblemButNeverQuotesTheReply() {
        String invalid = "{\"status\":\"SECRET-REQUIREMENT\",\"confidence\":\"high\"}";
        ScriptedChatModel model = ScriptedChatModel.scripted()
                .respondsWith(invalid).respondsWith(invalid).respondsWith(invalid).respondsWith(invalid);
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded());

        assertThatThrownBy(() -> agent.run("are we ready?", this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Semantic.class);
                    assertThat(ex.failure().reason()).isEqualTo("schema-invalid");
                    assertThat(ex.getMessage()).contains("/confidence").doesNotContain("SECRET", "high");
                    assertThat(ex.getCause()).isNull();
                });
        assertThat(model.callCount()).as("Spring AI's validation advisor repairs a reply three times").isEqualTo(4);
        assertThat(this.observer.repairs()).containsExactly(3);
        assertThat(this.observer.violations()).containsExactly("probe/schema");
    }

    @Test
    void aReplyThatPassesItsSchemaButDoesNotBindIsUnparseableAndNeverQuoted() {
        String huge = "123456789012345678901";
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("{\"count\":" + huge + "}");
        AgentSpec<String, Tally> spec = AgentSpec.of(new AgentId("probe"), String.class, Tally.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input)
                .build();

        assertThatThrownBy(() -> anthropic(spec, model, false).run("count them", this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Semantic.class);
                    assertThat(ex.failure().reason()).isEqualTo("unparseable");
                    assertThat(ex.getMessage()).doesNotContain(huge);
                    assertThat(ex.getCause()).isNull();
                });
        assertThat(model.callCount()).isEqualTo(1);
        assertThat(this.observer.violations()).isEmpty();
    }

    @Test
    void aModelThatTakesASchemaIsSentItInsteadOfFormatInstructions() {
        ScriptedChatModel model = ScriptedChatModel.scripted().withOptions(AnthropicChatOptions.builder().build())
                .respondsWith(VALID);

        assertThat(anthropic(spec().build(), model, true).run("are we ready?", this.session).status())
                .isEqualTo("READY");

        BeanOutputConverter<Verdict> converter = new BeanOutputConverter<>(Verdict.class);
        Prompt sent = model.lastPrompt();
        JsonNode schema = JsonFixtures.MAPPER.readTree(((StructuredOutputChatOptions) sent.getOptions()).getOutputSchema());
        JsonNode expected = JsonFixtures.MAPPER.readTree(converter.getJsonSchema());
        assertThat(schema.get("properties")).isEqualTo(expected.get("properties"));
        assertThat(schema.get("required")).isEqualTo(expected.get("required"));
        assertThat(sent.getUserMessage().getText()).doesNotContain(converter.getFormat());
    }

    @Test
    void anyOtherModelReadsTheFormatInstructionsAfterTheUserMessage() {
        ScriptedChatModel model = ScriptedChatModel.scripted().withOptions(AnthropicChatOptions.builder().build())
                .respondsWith(VALID);

        assertThat(anthropic(spec().build(), model, false).run("are we ready?", this.session).status())
                .isEqualTo("READY");

        Prompt sent = model.lastPrompt();
        assertThat(((StructuredOutputChatOptions) sent.getOptions()).getOutputSchema()).isNull();
        assertThat(sent.getUserMessage().getText()).startsWith("are we ready?")
                .endsWith(new BeanOutputConverter<>(Verdict.class).getFormat());
    }

    @Test
    void aDisabledModelIsRefusedBeforeAnythingIsSent() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(VALID);
        ModelGate disabled = resolved -> {
            throw new ModelLimitsException(resolved.role(), resolved.model(), "serves fewer tokens than its profile says");
        };
        ChatClientAgent<String, Verdict> agent = agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded(),
                disabled);

        assertThatThrownBy(() -> agent.run("are we ready?", this.session)).isInstanceOf(ModelLimitsException.class);
        assertThat(model.callCount()).isZero();
    }

    @Test
    void requiredMemoryThatCannotFitIsRefusedAndCountedBeforeTheModelIsCalled() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(VALID);
        post(MemoryId.REQUIREMENTS, "The service must ".repeat(400));
        AgentSpec<String, Verdict> spec = spec().reads(MemoryRead.latest(MemoryId.REQUIREMENTS)
                .withPriority(ReadPriority.REQUIRED)).build();

        assertThatThrownBy(() -> agent(spec, model, ModelProvider.ANTHROPIC, new ContextBudget(1000, 100, 200),
                ModelGate.open(), List.of()).run("are we ready?", this.session))
                .isInstanceOfSatisfying(StepFailureException.class,
                        ex -> assertThat(ex.failure().reason()).isEqualTo("context-budget"));
        assertThat(model.callCount()).isZero();
        assertThat(this.observer.violations()).containsExactly("probe/context-budget");
    }

    @Test
    void everyPlannedPromptIsMeasured() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(VALID);

        agent(model, ModelProvider.ANTHROPIC, ContextBudget.unbounded()).run("are we ready?", this.session);

        assertThat(this.observer.contexts()).containsExactly("probe/fit");
    }

    @Test
    void theBoardToolReadsTheRunsOwnWorkAndItsResultIsCapped() {
        post(MemoryId.REQUIREMENTS, "Must do X. " + "detail ".repeat(3000));
        ScriptedChatModel model = ScriptedChatModel.scripted()
                .respondsWithToolCall("boardGet", "{\"sequence\":1}")
                .respondsWith(VALID);
        AgentSpec<String, Verdict> spec = spec().tools(BoardTools.ID)
                .reads(MemoryRead.latest(MemoryId.REQUIREMENTS).withPriority(ReadPriority.OPTIONAL))
                .build();
        List<ToolCallback> tools = Arrays.stream(ToolCallbacks.from(new BoardTools(this.memory)))
                .<ToolCallback>map(tool -> new CappedToolCallback(tool, TestAgents.estimator(), 200))
                .toList();

        Verdict verdict = agent(spec, model, ModelProvider.ANTHROPIC, new ContextBudget(2000, 100, 200),
                ModelGate.open(), tools).run("are we ready?", this.session);

        assertThat(verdict.status()).isEqualTo("READY");
        assertThat(model.recordedPrompts().getFirst().getUserMessage().getText())
                .contains("## Omitted memory")
                .contains("boardGet");
        String toolResult = ((ToolResponseMessage) model.lastPrompt().getInstructions().stream()
                .filter(ToolResponseMessage.class::isInstance)
                .findFirst()
                .orElseThrow()).getResponses().getFirst().responseData();
        assertThat(toolResult).contains("e1 in requirements").contains("Must do X.")
                .contains("[Tool result cut to 200 of about");
    }

    /**
     * With {@code on-limit-exceeded: throw}, a tool loop that spends its call limit answers without asking
     * the model, and that answer fails the attempt as {@code tool-limit} instead of being read as the
     * agent's output.
     */
    @Test
    void aToolLoopThatSpendsItsCallLimitFailsTheAttempt() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        ScriptedChatModel model = ScriptedChatModel.scripted()
                .respondsWithToolCall("boardGet", "{\"sequence\":1}")
                .respondsWithToolCall("boardGet", "{\"sequence\":1}")
                .respondsWith(VALID);
        AgentSpec<String, Verdict> spec = spec().tools(BoardTools.ID).build();
        ChatClient client = ChatClient.builder(model, ObservationRegistry.NOOP, null, null,
                        ToolCallingAdvisor.builder().toolCallingManager(DefaultToolCallingManager.builder()
                                .maxTotalToolCalls(1)
                                .onLimitExceeded(ToolCallLimitBehavior.THROW)
                                .build()))
                .defaultSystem(spec.composedSystemPrompt())
                .defaultAdvisors(new CallGuardAdvisor(OfflineProviders.of(ModelProvider.ANTHROPIC)))
                .defaultTools(new BoardTools(this.memory))
                .build();
        ChatClientAgent<String, Verdict> agent = agent(spec, resolved(ModelProvider.ANTHROPIC, profile(false)), client,
                ContextBudget.unbounded(), ModelGate.open());

        assertThatThrownBy(() -> agent.run("are we ready?", this.session))
                .isInstanceOfSatisfying(StepFailureException.class,
                        ex -> assertThat(ex.failure().reason()).isEqualTo("tool-limit"));
        assertThat(model.callCount()).as("the loop answered the second tool call itself").isEqualTo(2);
    }

    private void post(MemoryId slice, String text) {
        this.memory.append(this.session.workId(), this.memory.head(this.session.workId()),
                Producer.source("requirements-fetcher"), List.of(new NewEntry(slice, "String", text)));
    }

    private ChatClientAgent<String, Verdict> agent(ScriptedChatModel model, ModelProvider provider,
            ContextBudget budget) {
        return agent(model, provider, budget, ModelGate.open());
    }

    private ChatClientAgent<String, Verdict> agent(ScriptedChatModel model, ModelProvider provider,
            ContextBudget budget, ModelGate gate) {
        return agent(spec().build(), model, provider, budget, gate, List.of());
    }

    private static AgentSpec.Builder<String, Verdict> spec() {
        return AgentSpec.of(new AgentId("probe"), String.class, Verdict.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input);
    }

    private ChatClientAgent<String, Verdict> agent(AgentSpec<String, Verdict> spec, ScriptedChatModel model,
            ModelProvider provider, ContextBudget budget, ModelGate gate, List<ToolCallback> tools) {
        ChatClient.Builder builder = ChatClient.builder(model)
                .defaultSystem(spec.composedSystemPrompt())
                .defaultAdvisors(new CallGuardAdvisor(OfflineProviders.of(provider)));
        if (!tools.isEmpty()) {
            builder.defaultToolCallbacks(tools);
        }
        return agent(spec, resolved(provider, profile(false)), builder.build(), budget, gate);
    }

    /** An Anthropic model with room for any request, whose profile says whether it takes an output schema. */
    private <O> ChatClientAgent<String, O> anthropic(AgentSpec<String, O> spec, ScriptedChatModel model,
            boolean nativeOutput) {
        ChatClient client = ChatClient.builder(model)
                .defaultSystem(spec.composedSystemPrompt())
                .defaultAdvisors(new CallGuardAdvisor(OfflineProviders.of(ModelProvider.ANTHROPIC)))
                .build();
        return agent(spec, resolved(ModelProvider.ANTHROPIC, profile(nativeOutput)), client, ContextBudget.unbounded(),
                ModelGate.open());
    }

    private <O> ChatClientAgent<String, O> agent(AgentSpec<String, O> spec, ResolvedModel resolved, ChatClient client,
            ContextBudget budget, ModelGate gate) {
        return new ChatClientAgent<>(spec, List.of(TestAgents.candidate(resolved, client, budget)), this.memory,
                JsonFixtures.codec(), JsonFixtures.MAPPER, TestAgents.runtime(this.observer, TestAgents.longTerm(),
                        TestAgents.router(gate, Clock.systemUTC())));
    }

    private static ModelProfile profile(boolean nativeOutput) {
        return ModelProfile.builder("probe-model").contextWindow(262144).maxOutputTokens(32768)
                .nativeStructuredOutput(nativeOutput).build();
    }

    private static ResolvedModel resolved(ModelProvider provider, ModelProfile profile) {
        return new ResolvedModel(ModelRole.DECISION, provider, "probe-model", profile, 1024, 0.0, null);
    }

    record Verdict(String status, double confidence) {
    }

    record Tally(int count) {
    }
}
