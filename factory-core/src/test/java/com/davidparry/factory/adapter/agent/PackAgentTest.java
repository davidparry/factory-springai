package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentOptions;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.Skill;
import com.davidparry.factory.domain.agent.SkillId;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.RecordingAgentObserver;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.Sessions;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PackAgentTest {

    private static final WorkId WORK = new WorkId("work-1");

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    @Test
    void aFactoryRecordedReplyIsNotWrittenAndARejectedEvidenceCheckFailsTheCall() {
        AgentSpec<String, Answer> recorded = probe().writeMemories(MemoryId.DECISIONS)
                .options(AgentOptions.recordedByFactory()).build();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}");
        assertThat(agent(recorded, model).run("ok", new AgentSession(WORK)).status()).isEqualTo("READY");
        assertThat(this.memory.head(WORK)).isZero();

        AgentSpec<String, Answer> checked = probe().options(AgentOptions.checked((input, output) -> {
            throw new IllegalArgumentException("the citation is missing");
        })).build();
        ScriptedChatModel again = ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}")
                .respondsWith("{\"status\":\"READY\"}").respondsWith("{\"status\":\"READY\"}")
                .respondsWith("{\"status\":\"READY\"}");
        assertThatThrownBy(() -> agent(checked, again).run("ok", Sessions.fresh()))
                .isInstanceOf(StepFailureException.class);
    }

    @Test
    void mapsTypedInputOntoTheUserMessageAndStructuredOutputOntoTheReturnType() {
        AgentSpec<String, Answer> spec = probe().build();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}");
        Agent<String, Answer> agent = agent(spec, model);

        Answer answer = agent.run("are we ready?", Sessions.fresh());

        assertThat(answer.status()).isEqualTo("READY");
        assertThat(model.lastPrompt().getSystemMessage().getText()).contains("You are a probe.")
                .contains("Always cite a criterion.");
        assertThat(model.lastPrompt().getUserMessage().getText()).contains("are we ready?");
    }

    @Test
    void aReadinessPassReceivesTheCheckoutTools() {
        ToolCallback tool = org.mockito.Mockito.mock(ToolCallback.class);
        org.mockito.Mockito.when(tool.getToolDefinition()).thenReturn(ToolDefinition.builder().name("list_requirements")
                .description("List the catalog.").inputSchema("{}").build());
        AgentSpec<String, Answer> spec = AgentSpec.of(AgentId.READINESS, String.class, Answer.class)
                .modelRole(ModelRole.DECISION).systemPrompt("Judge.").userMessage(input -> input).build();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}");
        Agent<String, Answer> agent = new PackAgent<>(spec,
                TestAgents.unprofiled(ChatClient.builder(model).build()), this.memory, this.codec, JsonFixtures.MAPPER,
                TestAgents.runtime(AgentObserver.none()), (id, work) -> List.of(tool));

        assertThat(agent.run("requirements", new AgentSession(WORK)).status()).isEqualTo("READY");
    }

    @Test
    void stringOutputIsTheRawCompletion() {
        AgentSpec<String, String> spec = AgentSpec.of(new AgentId("echo"), String.class, String.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("Echo.")
                .userMessage(input -> input)
                .build();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("pong");
        Agent<String, String> agent = agent(spec, model);

        assertThat(agent.run("ping", new AgentSession(WORK))).isEqualTo("pong");
        ScriptedChatModel retrying = ScriptedChatModel.scripted().respondsWith("first").respondsWith("second");
        PackAgent<String, String> gated = (PackAgent<String, String>) agent(spec, retrying);
        gated.gated(new OutputGate() {
            @Override
            public <O> OutputGate.Passed<O> pass(AgentSpec<?, O> ignored, String task, AgentSession session, O output,
                    java.util.function.Function<String, O> again) {
                return new OutputGate.Passed<>(again.apply("again"), List.of());
            }
        });
        assertThat(gated.run("ping", new AgentSession(WORK))).isEqualTo("second");
        assertThat(agent.id()).isEqualTo(new AgentId("echo"));
        assertThat(agent.inputType()).isEqualTo(String.class);
        assertThat(agent.outputType()).isEqualTo(String.class);
        assertThat(this.memory.head(WORK)).as("an agent without write slices leaves the board alone").isZero();
    }

    @Test
    void aTextAgentWhoseReplyHasNoTextFailsAsEmptyOutput() {
        AgentSpec<String, String> spec = AgentSpec.of(new AgentId("echo"), String.class, String.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("Echo.")
                .userMessage(input -> input)
                .build();
        ScriptedChatModel model = new ScriptedChatModel() {
            @Override
            public ChatResponse call(Prompt prompt) {
                super.call(prompt);
                return new ChatResponse(List.of());
            }
        }.respondsWith("unused");

        assertThatThrownBy(() -> agent(spec, model).run("ping", new AgentSession(WORK)))
                .isInstanceOfSatisfying(StepFailureException.class, failed -> assertThat(failed.failure())
                        .isEqualTo(new StepFailure.Semantic(ReasonCode.EMPTY_OUTPUT, "the model returned no text")));
    }

    @Test
    void aModelThatReturnsNoResponseFailsTheAttempt() {
        AgentSpec<String, String> echo = AgentSpec.of(new AgentId("echo"), String.class, String.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("Echo.")
                .userMessage(input -> input)
                .build();

        assertThatThrownBy(() -> agent(echo, silent()).run("ping", new AgentSession(WORK)))
                .isInstanceOfSatisfying(StepFailureException.class, failed -> assertThat(failed.failure())
                        .isEqualTo(new StepFailure.Semantic(ReasonCode.EMPTY_OUTPUT, "the model returned no text")));
        assertThatThrownBy(() -> agent(probe().build(), silent()).run("are we ready?", Sessions.fresh()))
                .isInstanceOfSatisfying(StepFailureException.class,
                        failed -> assertThat(failed.failure().is(ReasonCode.SCHEMA_INVALID)).isTrue());
    }

    @Test
    void drawsNamedMemoriesIntoTheUserMessageAndWritesTheGuardedOutput() {
        AgentSpec<String, Answer> spec = probe().readMemories(MemoryId.REQUIREMENTS)
                .writeMemories(MemoryId.DECISIONS)
                .guard(answer -> new Answer(answer.status() + " (checked)"))
                .build();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}");
        this.memory.append(WORK, 0, Producer.source("requirements-fetcher"),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, "Must do X.")));

        Answer answer = agent(spec, model).run("are we ready?", new AgentSession(WORK));

        assertThat(answer.status()).isEqualTo("READY (checked)");
        assertThat(model.lastPrompt().getUserMessage().getText()).contains("## Memory: requirements")
                .contains("Must do X.")
                .contains("are we ready?");
        MemoryEntry written = this.memory.latest(WORK, MemoryId.DECISIONS).orElseThrow();
        assertThat(written.producer()).isEqualTo(Producer.agent("probe"));
        assertThat(written.type()).isEqualTo("Answer");
        assertThat(this.codec.decode(written, Answer.class)).as("the board holds what the guard let through")
                .isEqualTo(answer);
    }

    @ParameterizedTest
    @ValueSource(strings = {"development.implement", "development.validate", "architecture.delivery-review",
            "tests.unit", "tests.red-review", "architecture.review"})
    void evidenceGatedAgentsReturnTheirCandidateWithoutPublishingMemories(String id) {
        AgentSpec<String, Answer> spec = AgentSpec.of(new AgentId(id), String.class, Answer.class)
                .modelRole(ModelRole.DECISION).systemPrompt("Judge.").userMessage(input -> input)
                .writeMemories(MemoryId.DECISIONS).options(AgentOptions.recordedByFactory()).build();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}");

        assertThat(agent(spec, model).run("Candidate evidence", new AgentSession(WORK))).isEqualTo(new Answer("READY"));
        assertThat(this.memory.latest(WORK, MemoryId.DECISIONS)).isEmpty();
    }

    @Test
    void aWriteToTheSameWorkDuringTheCallRefusesTheAgentsWrite() {
        AgentSpec<String, Answer> spec = probe().writeMemories(MemoryId.DECISIONS).build();
        MemoryStore board = this.memory;
        ScriptedChatModel model = new ScriptedChatModel() {
            @Override
            public ChatResponse call(Prompt prompt) {
                board.append(WORK, board.head(WORK), Producer.human(),
                        List.of(PackAgentTest.this.codec.entry(MemoryId.PRIOR_QA, "A: billing only")));
                return super.call(prompt);
            }
        }.respondsWith("{\"status\":\"READY\"}");

        assertThatThrownBy(() -> agent(spec, model).run("are we ready?", new AgentSession(WORK)))
                .isInstanceOfSatisfying(MemoryConflictException.class,
                        conflict -> assertThat(conflict.producer()).contains(Producer.agent("probe")));
        assertThat(this.memory.latest(WORK, MemoryId.DECISIONS)).isEmpty();
        assertThat(this.memory.history(WORK)).extracting(MemoryEntry::producer).containsExactly(Producer.human());
    }

    @Test
    void theGuardSeesTheBoardIncludingSlicesThePromptNeverDrew() {
        this.memory.append(WORK, 0, Producer.source("requirements-fetcher"),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, "Must do X.")));
        List<String> seen = new ArrayList<>();
        OutputGuard<Answer> boardGuard = new OutputGuard<>() {
            @Override
            public Answer verify(Answer output) {
                throw new AssertionError("the connector must hand the guard the board");
            }

            @Override
            public Answer verify(Answer output, BoardView board) {
                board.latest(MemoryId.REQUIREMENTS, String.class).ifPresent(seen::add);
                return output;
            }
        };
        AgentSpec<String, Answer> spec = probe().guard(boardGuard).build();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}");

        agent(spec, model).run("are we ready?", new AgentSession(WORK));

        assertThat(seen).containsExactly("Must do X.");
        assertThat(model.lastPrompt().getUserMessage().getText()).doesNotContain("Must do X.");
    }

    @Test
    void eachRuleThatCorrectedTheAnswerIsReportedWithTheModelThatGaveIt() {
        AgentSpec<String, Answer> spec = probe().writeMemories(MemoryId.DECISIONS).guard(correcting()).build();
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}");
        RecordingAgentObserver observer = new RecordingAgentObserver();

        Answer answer = agent(spec, model, observer).run("are we ready?", new AgentSession(WORK));

        assertThat(answer.status()).isEqualTo("NEEDS_CLARIFICATION");
        assertThat(this.codec.decode(this.memory.latest(WORK, MemoryId.DECISIONS).orElseThrow(), Answer.class))
                .isEqualTo(answer);
        assertThat(observer.corrections()).containsExactly("probe/unprofiled/ready-without-citation");
        assertThat(observer.verified()).as("the output the guard kept")
                .containsExactly("probe/unprofiled/Answer[status=NEEDS_CLARIFICATION]");
    }

    @Test
    void aCorrectionIsNotReportedWhenTheBoardRefusesTheWrite() {
        AgentSpec<String, Answer> spec = probe().writeMemories(MemoryId.DECISIONS).guard(correcting()).build();
        MemoryStore board = this.memory;
        ScriptedChatModel model = new ScriptedChatModel() {
            @Override
            public ChatResponse call(Prompt prompt) {
                board.append(WORK, board.head(WORK), Producer.human(),
                        List.of(PackAgentTest.this.codec.entry(MemoryId.PRIOR_QA, "A: billing only")));
                return super.call(prompt);
            }
        }.respondsWith("{\"status\":\"READY\"}");
        RecordingAgentObserver observer = new RecordingAgentObserver();

        assertThatThrownBy(() -> agent(spec, model, observer).run("are we ready?", new AgentSession(WORK)))
                .isInstanceOf(MemoryConflictException.class);
        assertThat(observer.corrections()).as("the retry that writes reports it").isEmpty();
        assertThat(observer.verified()).isEmpty();
    }

    @Test
    void anAnswerTheGuardRefusesIsAGuardrailViolationUnderItsRuleAndIsNotWritten() {
        AgentSpec<String, Answer> spec = probe().writeMemories(MemoryId.DECISIONS)
                .guard(refusing(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, "a draft needs a component")))
                .build();
        List<String> violations = new ArrayList<>();
        AgentObserver observer = new AgentObserver() {
            @Override
            public void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
                violations.add(agent.value() + "/" + model + "/" + rule.code());
            }
        };

        assertThatThrownBy(() -> agent(spec, ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}"),
                observer).run("are we ready?", new AgentSession(WORK)))
                .isInstanceOfSatisfying(StepFailureException.class,
                        refused -> assertThat(refused.failure().detail()).isEqualTo("a draft needs a component"));
        assertThat(violations).containsExactly("probe/unprofiled/schema-invalid");
        assertThat(this.memory.latest(WORK, MemoryId.DECISIONS)).isEmpty();

        AgentSpec<String, Answer> unnamed = probe().guard(refusing(new StepFailure.Semantic("http-418", "teapot")))
                .build();
        assertThatThrownBy(() -> agent(unnamed, ScriptedChatModel.scripted().respondsWith("{\"status\":\"READY\"}"),
                observer).run("are we ready?", new AgentSession(WORK))).isInstanceOf(StepFailureException.class);
        assertThat(violations).as("a code no rule spells is not tagged").hasSize(1);
    }

    private static OutputGuard<Answer> refusing(StepFailure failure) {
        return output -> {
            throw new StepFailureException(failure);
        };
    }

    /** Turns READY into NEEDS_CLARIFICATION under the citation rule. */
    private static OutputGuard<Answer> correcting() {
        return new OutputGuard<>() {
            @Override
            public Answer verify(Answer output) {
                return new Answer("NEEDS_CLARIFICATION");
            }

            @Override
            public Checked<Answer> check(Answer output, BoardView board) {
                return new Checked<>(verify(output), List.of(ReasonCode.READY_WITHOUT_CITATION));
            }
        };
    }

    private <O> Agent<String, O> agent(AgentSpec<String, O> spec, ScriptedChatModel model) {
        return agent(spec, model, AgentObserver.none());
    }

    private <O> Agent<String, O> agent(AgentSpec<String, O> spec, ScriptedChatModel model, AgentObserver observer) {
        return new PackAgent<>(spec,
                TestAgents.unprofiled(ChatClient.builder(model).defaultSystem(spec.composedSystemPrompt()).build()),
                this.memory, this.codec, JsonFixtures.MAPPER, TestAgents.runtime(observer));
    }

    private static ScriptedChatModel silent() {
        return new ScriptedChatModel() {
            @Override
            public ChatResponse call(Prompt prompt) {
                super.call(prompt);
                return null;
            }
        }.respondsWith("unused").respondsWith("unused").respondsWith("unused").respondsWith("unused");
    }

    private static AgentSpec.Builder<String, Answer> probe() {
        return AgentSpec.of(new AgentId("probe"), String.class, Answer.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .skills(new Skill(new SkillId("cite"), "Cite", "Always cite a criterion."))
                .userMessage(input -> input);
    }

    public record Answer(String status) {
    }
}
