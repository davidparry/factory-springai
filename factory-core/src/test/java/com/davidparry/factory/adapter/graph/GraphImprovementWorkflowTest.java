package com.davidparry.factory.adapter.graph;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.improvement.InMemoryImprovementStore;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.ImprovementModels;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Triage, draft and review answer in the structured replies their schemas name. A reply that cannot
 * be read is kept as an instruction, and a draft that review or the allowlist rejects is drafted and
 * reviewed once more.
 */
class GraphImprovementWorkflowTest {

    private static final Instant NOON = Instant.parse("2026-11-23T12:00:00Z");

    private static final LeasedPass PASS = new LeasedPass(UUID.randomUUID(), new WorkId("billing"), RunStatus.FAILED,
            "status: failed\nreason: schema-invalid\n");

    /** A screen decision, an improvement call and a judgment, then the agent that ran. */
    private static final List<ReplayTurn> TURNS = List.of(
            new ReplayTurn(1, null, null, null, null, TurnKind.SCREEN, "outcome: allowed"),
            new ReplayTurn(2, "improvement.triage", 1, null, "qwen", TurnKind.MODEL, "an earlier triage"),
            new ReplayTurn(3, "design.components", null, null, null, TurnKind.JUDGMENT, "an earlier judgment"),
            new ReplayTurn(4, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n{\"status\":\"READY\"}"));

    private static final String PACK_TRIAGE = triage("readiness", "pack", "the pack let a vague requirement through");

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    private final ClasspathAgentPackLoader packs = new ClasspathAgentPackLoader(new DefaultResourceLoader());

    private final List<String> prompts = new ArrayList<>();

    @Test
    void aTriageThatFailsIsKeptAsAnInstructionForTheFirstAgentThatRan() {
        GraphImprovementWorkflow workflow = new GraphImprovementWorkflow(this.packs, this.store,
                new ImprovementModels((agent, system, user) -> {
                    this.prompts.add(user);
                    throw new IllegalStateException("model down");
                }));

        Decision decision = workflow.decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment()).satisfies(judgment -> {
            assertThat(judgment.agent()).isEqualTo("readiness");
            assertThat(judgment.verdict()).isEqualTo(Verdict.MISSED);
            assertThat(judgment.changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
            assertThat(judgment.suggestion()).isEqualTo("Triage could not read this pass: IllegalStateException");
        });
        assertThat(this.prompts).singleElement().satisfies(prompt -> assertThat(prompt)
                .contains("{\"status\":\"READY\"}")
                .contains("METRICS\nstatus: failed")
                .doesNotContain("an earlier triage")
                .doesNotContain("an earlier judgment"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "I cannot tell which agent failed.", "{the readiness agent}",
            "Triage: {\"agent\":\"readiness\",\"verdict\":\"missed\",\"changeKind\":\"pack\"}",
            "{\"agent\":[\"readiness\"],\"verdict\":\"missed\",\"changeKind\":\"pack\"}",
            "{\"agent\":\"improvement.triage\",\"verdict\":\"missed\",\"changeKind\":\"pack\"}",
            "{\"agent\":\" \",\"verdict\":\"missed\",\"changeKind\":\"pack\"}",
            "{\"agent\":null,\"verdict\":\"missed\",\"changeKind\":\"pack\"}" })
    void aTriageThatNamesNoAgentIsKeptForTheFirstAgentThatRan(String reply) {
        Decision decision = workflow(reply).decide(PASS, TURNS);

        assertThat(decision.judgment().agent()).isEqualTo("readiness");
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion()).isEqualTo("Triage did not name an agent.");
        assertThat(this.prompts).hasSize(1);
    }

    @Test
    void aPassWhereNoAgentRanIsKeptForTheScreen() {
        Decision decision = workflow("{\"verdict\":\"missed\"}").decide(PASS, List.of(TURNS.get(0), TURNS.get(2)));

        assertThat(decision.judgment().agent()).isEqualTo("screen");
    }

    @Test
    void anUnknownVerdictAndChangeKindAreKeptAsAMissedInstructionWithoutADraft() {
        Decision decision = workflow("{\"agent\":\"readiness\",\"verdict\":\"maybe\",\"changeKind\":\"refactor\"}")
                .decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().verdict()).isEqualTo(Verdict.MISSED);
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion()).isEqualTo("Triage gave no suggestion.");
        assertThat(this.prompts).hasSize(1);
    }

    @Test
    void anAcceptedCodeChangeIsDraftedWithTheAgentsEarlierJudgments() {
        var earlier = this.store.open(new WorkId("earlier"), NOON);
        this.store.append(earlier, new TurnDraft("readiness", 1, null, "qwen", TurnKind.MODEL, "reply"));
        this.store.finish(earlier, RunStatus.COMPLETED, "metrics");
        this.store.saveJudgment(earlier, Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question"));
        String path = "factory-core/src/main/java/com/davidparry/factory/domain/readiness/Gate.java";

        Decision decision = workflow(
                triage("readiness", "code", "an empty requirement was judged ready"),
                "{\"suggestion\":\"refuse an empty requirement\",\"files\":[{\"path\":\"" + path
                        + "\",\"content\":\"class Gate {}\"}]}",
                "{\"accepted\":\"true\"}").decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.CODE);
        assertThat(decision.judgment().suggestion()).isEqualTo("refuse an empty requirement");
        assertThat(decision.judgment().edits()).extracting(FileEdit::path).containsExactly(path);
        assertThat(this.prompts.get(1))
                .contains("Allowed paths: a .java file under factory-core/src/main/java/")
                .contains("partial instruction\nask one question");
        assertThat(this.prompts.get(2)).contains("File: " + path + "\nclass Gate {}");
    }

    @Test
    void anAcceptedConfigurationChangeKeepsTheReviewersSuggestion() {
        Decision decision = workflow(
                triage("readiness", "configuration", "the step ran out of tokens"),
                "{\"suggestion\":\"raise the budget\",\"files\":[{\"path\":"
                        + "\"factory-app/src/main/resources/application.yml\",\"content\":\"factory: {}\"}]}",
                "{\"accepted\":true,\"suggestion\":\"the budget fits the replay\"}").decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.CONFIGURATION);
        assertThat(decision.judgment().suggestion()).isEqualTo("the budget fits the replay");
        assertThat(this.prompts.get(1))
                .contains("Allowed paths: an application yml file under factory-app/src/main/resources/")
                .contains("Earlier judgments of this agent:\n(none)\n");
    }

    @Test
    void aDraftWithNoAllowedFilesIsDraftedAgainAndAnUnreadableReviewRejectsIt() {
        Decision decision = workflow(PACK_TRIAGE,
                "Here is the new pack.",
                "{\"accepted\":true}",
                "{\"suggestion\":\"narrower\",\"files\":[]}",
                "Looks good to me.").decide(PASS, TURNS);

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion()).isEqualTo("The review reply was not JSON.");
        assertThat(decision.judgment().edits()).isEmpty();
        assertThat(this.prompts.get(2)).contains("Draft: The draft reply was not JSON.\nFiles: none\n");
        assertThat(this.prompts.get(3))
                .contains("The previous draft was rejected: The files are not an allowlisted pack change for readiness.");
        assertThat(this.prompts.get(4)).contains("Draft: narrower\nFiles: none\n");
    }

    @Test
    void aDraftWhoseFilesAreNotAListOfFilesCannotBeRead() {
        workflow(PACK_TRIAGE, "{\"suggestion\":\"narrower\",\"files\":\"agents/readiness/system.md\"}",
                "{\"accepted\":false}", "{\"suggestion\":\"narrower\"}", "{\"accepted\":false}").decide(PASS, TURNS);

        assertThat(this.prompts.get(2)).contains("Draft: The draft reply was not JSON.\nFiles: none\n");
        assertThat(this.prompts.get(4)).as("a draft with no files").contains("Draft: narrower\nFiles: none\n");
    }

    @Test
    void aDraftsFilesWithoutAPathOrContentAreLeftOut() {
        Decision decision = workflow(PACK_TRIAGE,
                "{\"suggestion\":\"name one default\",\"files\":[null,{\"path\":\"agents/readiness/system.md\"},"
                        + "{\"content\":\"Assume one default.\"},"
                        + "{\"path\":\"agents/readiness/system.md\",\"content\":\"Assume one default.\"}]}",
                "{\"accepted\":true}").decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().edits()).containsExactly(
                new FileEdit("agents/readiness/system.md", "Assume one default."));
        assertThat(decision.judgment().suggestion()).isEqualTo("name one default");
    }

    @Test
    void aDraftThatEditsAPacksAgentMdIsRefusedEvenWhenTheReviewAcceptsIt() {
        String draft = "{\"suggestion\":\"ask nobody\",\"files\":[{\"path\":\"agents/readiness/agent.md\","
                + "\"content\":\"---\\nid: readiness\\nmodel-role: decision\\n---\"}]}";

        Decision decision = workflow(PACK_TRIAGE, draft, "{\"accepted\":true}", draft, "{\"accepted\":true}")
                .decide(PASS, TURNS);

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().edits()).extracting(FileEdit::path).containsExactly("agents/readiness/agent.md");
        assertThat(this.prompts.get(3))
                .contains("The previous draft was rejected: The files are not an allowlisted pack change for readiness.");
    }

    @ParameterizedTest
    @CsvSource({ "pack, factory-app/src/main/resources/application.yml",
            "code, agents/readiness/system.md",
            "configuration, factory-core/src/main/java/com/davidparry/factory/domain/readiness/Gate.java" })
    void anAllowedFileOfAnotherKindOfChangeIsRefused(String kind, String path) {
        String draft = "{\"suggestion\":\"name one default\",\"files\":[{\"path\":\"" + path
                + "\",\"content\":\"one default\"}]}";

        Decision decision = workflow(triage("readiness", kind, "the step ran out of tokens"), draft,
                "{\"accepted\":true}", draft, "{\"accepted\":true}").decide(PASS, TURNS);

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(this.prompts.get(3)).contains("The previous draft was rejected: The files are not an allowlisted "
                + kind + " change for readiness.");
    }

    @Test
    void aPackChangeMayEditTheDirectoryThePackShipsInWhenItIsNotNamedForTheAgent() {
        String draft = "{\"suggestion\":\"only real ids\",\"files\":[{\"path\":\"agents/design-components/system.md\","
                + "\"content\":\"Use only the ids the requirements give.\"}]}";

        Decision decision = workflow(triage("design.components", "pack", "invented requirement ids"), draft,
                "{\"accepted\":true}").decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().edits()).extracting(FileEdit::path)
                .containsExactly("agents/design-components/system.md");
    }

    @Test
    void aBlankSuggestionIsReplacedLikeAMissingOne() {
        Decision decision = workflow(triage("readiness", "none", " ")).decide(PASS, TURNS);

        assertThat(decision.judgment().suggestion()).isEqualTo("Triage gave no suggestion.");
    }

    @Test
    void aReviewThatRejectsWithoutAReasonIsDraftedAgain() {
        String draft = "{\"suggestion\":\"name one default\",\"files\":[{\"path\":\"agents/readiness/system.md\","
                + "\"content\":\"Assume one default.\"}]}";

        Decision decision = workflow(PACK_TRIAGE, draft, "{\"accepted\":false}",
                draft, "{\"accepted\":true,\"suggestion\":\"one default is enough\"}").decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.PACK);
        assertThat(decision.judgment().suggestion()).isEqualTo("one default is enough");
        assertThat(decision.judgment().edits()).extracting(FileEdit::path).containsExactly("agents/readiness/system.md");
        assertThat(this.prompts.get(3)).contains("The previous draft was rejected: The draft was rejected.");
    }

    @Test
    void aReviewThatRejectsGivesItsReasonToTheRedraft() {
        String draft = "{\"suggestion\":\"name one default\",\"files\":[{\"path\":\"agents/readiness/system.md\","
                + "\"content\":\"Assume one default.\"}]}";

        workflow(PACK_TRIAGE, draft, "{\"accepted\":false,\"suggestion\":\"say which default\"}", draft,
                "{\"accepted\":true}").decide(PASS, TURNS);

        assertThat(this.prompts.get(3)).contains("The previous draft was rejected: say which default\n");
    }

    @Test
    void anEmptyDraftReplyIsKeptAsAnInstruction() {
        Decision decision = workflow(PACK_TRIAGE, " ").decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().agent()).isEqualTo("readiness");
        assertThat(decision.judgment().verdict()).isEqualTo(Verdict.PARTIAL);
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion())
                .isEqualTo("The improvement workflow could not draft this pass: IllegalStateException");
    }

    @Test
    void aRedraftThatFailsIsKeptAsAnInstruction() {
        String draft = "{\"suggestion\":\"name one default\",\"files\":[{\"path\":\"agents/readiness/system.md\","
                + "\"content\":\"Assume one default.\"}]}";

        Decision decision = workflow(PACK_TRIAGE, draft, "{\"accepted\":false}", null).decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().edits()).isEmpty();
        assertThat(decision.judgment().suggestion())
                .isEqualTo("The improvement workflow could not draft this pass: IllegalStateException");
    }

    @Test
    void eachAgentIsAskedWithItsPacksSystemPromptAndTheSchemaOfItsReply() {
        List<String> systems = new ArrayList<>();
        List<String> agents = new ArrayList<>();
        List<String> replies = new ArrayList<>(List.of(PACK_TRIAGE,
                "{\"suggestion\":\"name one default\",\"files\":[{\"path\":\"agents/readiness/system.md\","
                        + "\"content\":\"Assume one default.\"}]}",
                "{\"accepted\":true}"));
        GraphImprovementWorkflow workflow = new GraphImprovementWorkflow(this.packs, this.store,
                new ImprovementModels((agent, system, user) -> {
                    agents.add(agent.value());
                    systems.add(system);
                    this.prompts.add(user);
                    return replies.removeFirst();
                }));

        workflow.decide(PASS, TURNS);

        assertThat(agents).containsExactly("improvement.triage", "improvement.draft", "improvement.review");
        assertThat(systems).containsExactly(system(AgentId.IMPROVEMENT_TRIAGE), system(AgentId.IMPROVEMENT_DRAFT),
                system(AgentId.IMPROVEMENT_REVIEW));
        assertThat(this.prompts.get(0)).startsWith("Replay:\n").contains("JSON Schema").contains("\"changeKind\"");
        assertThat(this.prompts.get(1)).startsWith("Target agent: readiness\n").contains("\"files\"");
        assertThat(this.prompts.get(2)).startsWith("Target agent: readiness\n").contains("\"accepted\"");
    }

    @Test
    void eachAgentSeesOnlyItsOwnRequest() {
        List<List<MessageType>> asked = new CopyOnWriteArrayList<>();
        List<String> replies = new ArrayList<>(List.of(PACK_TRIAGE,
                "{\"suggestion\":\"name one default\",\"files\":[{\"path\":\"agents/readiness/system.md\","
                        + "\"content\":\"Assume one default.\"}]}",
                "{\"accepted\":false}", "{\"suggestion\":\"name it\",\"files\":[]}", "{\"accepted\":false}"));
        ChatModel model = prompt -> {
            asked.add(prompt.getInstructions().stream().map(Message::getMessageType).toList());
            return new ChatResponse(List.of(new Generation(new AssistantMessage(replies.removeFirst()))));
        };

        new GraphImprovementWorkflow(this.packs, this.store, agent -> ChatClient.builder(model)).decide(PASS, TURNS);

        assertThat(asked).hasSize(5).allSatisfy(
                messages -> assertThat(messages).containsExactly(MessageType.SYSTEM, MessageType.USER));
    }

    @Test
    void aWorkflowOnTheFactorysModelsResolvesEachAgentsDecisionModelOnItsFirstCall() {
        GuardedChatClientFactory chatClients = mock(GuardedChatClientFactory.class);
        ResolvedModel model = mock(ResolvedModel.class);
        when(chatClients.candidates(any(), any(), any())).thenReturn(List.of(model));
        when(chatClients.builderFor(model)).thenAnswer(call -> new ImprovementModels(
                (agent, system, user) -> triage("readiness", "none", "the provider was down")).apply(
                        AgentId.IMPROVEMENT_TRIAGE));

        GraphImprovementWorkflow workflow = new GraphImprovementWorkflow(chatClients, this.packs, this.store);
        verifyNoInteractions(chatClients);
        Decision first = workflow.decide(PASS, TURNS);
        workflow.decide(PASS, TURNS);

        assertThat(first.judgment().changeKind()).isEqualTo(ChangeKind.NONE);
        assertThat(first.judgment().suggestion()).isEqualTo("the provider was down");
        verify(chatClients, times(1)).candidates(AgentId.IMPROVEMENT_TRIAGE, ModelRole.DECISION, LlmOptions.none());
        verify(chatClients, times(1)).builderFor(model);
    }

    private String system(AgentId agent) {
        return this.packs.load().stream().filter(pack -> pack.id().equals(agent)).map(AgentPack::composedSystemPrompt)
                .findFirst().orElseThrow();
    }

    /** A workflow whose agents give {@code replies} in turn, a null reply standing for an empty one. */
    private GraphImprovementWorkflow workflow(String... replies) {
        List<String> pending = new ArrayList<>(Arrays.asList(replies));
        return new GraphImprovementWorkflow(this.packs, this.store, new ImprovementModels((agent, system, user) -> {
            this.prompts.add(user);
            assertThat(pending).as("reply for " + agent.value()).isNotEmpty();
            return pending.removeFirst();
        }));
    }

    private static String triage(String agent, String kind, String suggestion) {
        return "{\"agent\":\"" + agent + "\",\"verdict\":\"partial\",\"changeKind\":\"" + kind + "\",\"suggestion\":\""
                + suggestion + "\"}";
    }
}
