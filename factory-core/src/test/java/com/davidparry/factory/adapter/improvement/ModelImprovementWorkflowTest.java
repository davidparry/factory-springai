package com.davidparry.factory.adapter.improvement;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.DefaultResourceLoader;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Triage, draft and review read the model's JSON replies. A reply that cannot be read is kept as
 * an instruction, and a draft that review or the allowlist rejects is drafted once more.
 */
class ModelImprovementWorkflowTest {

    private static final Instant NOON = Instant.parse("2026-11-23T12:00:00Z");

    private static final LeasedPass PASS = new LeasedPass(UUID.randomUUID(), new WorkId("billing"), RunStatus.FAILED,
            "status: failed\nreason: schema-invalid\n");

    /** A screen decision, an improvement call and a judgment, then the agent that ran. */
    private static final List<ReplayTurn> TURNS = List.of(
            new ReplayTurn(1, null, null, null, null, TurnKind.SCREEN, "outcome: allowed"),
            new ReplayTurn(2, "improvement.triage", 1, null, "qwen", TurnKind.MODEL, "an earlier triage"),
            new ReplayTurn(3, "design.components", null, null, null, TurnKind.JUDGMENT, "an earlier judgment"),
            new ReplayTurn(4, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n{\"status\":\"READY\"}"));

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    private final ClasspathAgentPackLoader packs = new ClasspathAgentPackLoader(new DefaultResourceLoader());

    private final JsonMapper json = JsonMapper.builder().build();

    private final List<String> prompts = new ArrayList<>();

    @Test
    void aTriageThatFailsIsKeptAsAnInstructionForTheFirstAgentThatRan() {
        ModelImprovementWorkflow workflow = new ModelImprovementWorkflow(this.packs, this.store, this.json,
                (agent, system, user) -> {
                    this.prompts.add(user);
                    throw new IllegalStateException("model down");
                });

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
            "{\"agent\":\"improvement.triage\",\"verdict\":\"missed\",\"changeKind\":\"pack\"}",
            "{\"agent\":null,\"verdict\":\"missed\",\"changeKind\":\"pack\"}" })
    void aTriageThatNamesNoAgentIsKeptForTheFirstAgentThatRan(String reply) {
        Decision decision = workflow(reply).decide(PASS, TURNS);

        assertThat(decision.judgment().agent()).isEqualTo("readiness");
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion()).isEqualTo("Triage did not name an agent.");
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
                .contains("Allowed paths: an application yml file under factory-app/src/main/resources/");
    }

    @Test
    void aDraftWithNoAllowedFilesIsDraftedAgainAndAnUnreadableReviewRejectsIt() {
        Decision decision = workflow(
                triage("readiness", "pack", "the pack let a vague requirement through"),
                "Here is the new pack.",
                "{\"accepted\":true}",
                "{\"suggestion\":\"narrower\",\"files\":\"agents/readiness/system.md\"}",
                "Looks good to me.").decide(PASS, TURNS);

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion()).isEqualTo("The review reply was not JSON.");
        assertThat(decision.judgment().edits()).isEmpty();
        assertThat(this.prompts.get(2)).contains("Draft: The draft reply was not JSON.\nFiles: none\n");
        assertThat(this.prompts.get(3))
                .contains("The previous draft was rejected: The files are not an allowlisted pack change for readiness.");
    }

    @Test
    void aDraftThatEditsAPacksAgentMdIsRefusedEvenWhenTheReviewAcceptsIt() {
        String draft = "{\"suggestion\":\"ask nobody\",\"files\":[{\"path\":\"agents/readiness/agent.md\","
                + "\"content\":\"---\\nid: readiness\\nmodel-role: decision\\n---\"}]}";

        Decision decision = workflow(
                triage("readiness", "pack", "the pack let a vague requirement through"),
                draft, "{\"accepted\":true}",
                draft, "{\"accepted\":true}").decide(PASS, TURNS);

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(this.prompts.get(3))
                .contains("The previous draft was rejected: The files are not an allowlisted pack change for readiness.");
    }

    @Test
    void aReviewThatRejectsWithoutAReasonIsDraftedAgain() {
        String draft = "{\"suggestion\":\"name one default\",\"files\":[{\"path\":\"agents/readiness/system.md\","
                + "\"content\":\"Assume one default.\"}]}";

        Decision decision = workflow(
                triage("readiness", "pack", "the pack let a vague requirement through"),
                draft, "{\"accepted\":false}",
                draft, "{\"accepted\":true,\"suggestion\":\"one default is enough\"}").decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.PACK);
        assertThat(decision.judgment().edits()).extracting(FileEdit::path).containsExactly("agents/readiness/system.md");
        assertThat(this.prompts.get(3)).contains("The previous draft was rejected: The draft was rejected.");
    }

    @Test
    void anEmptyDraftReplyIsKeptAsAnInstruction() {
        Decision decision = workflow(triage("readiness", "pack", "the pack let a vague requirement through"), " ")
                .decide(PASS, TURNS);

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion())
                .isEqualTo("The improvement workflow could not draft this pass: IllegalStateException");
    }

    private ModelImprovementWorkflow workflow(String... replies) {
        List<String> pending = new ArrayList<>(List.of(replies));
        return new ModelImprovementWorkflow(this.packs, this.store, this.json, (agent, system, user) -> {
            this.prompts.add(user);
            assertThat(pending).as("reply for " + agent.value()).isNotEmpty();
            return pending.removeFirst();
        });
    }

    private static String triage(String agent, String kind, String suggestion) {
        return "{\"agent\":\"" + agent + "\",\"verdict\":\"partial\",\"changeKind\":\"" + kind + "\",\"suggestion\":\""
                + suggestion + "\"}";
    }
}
