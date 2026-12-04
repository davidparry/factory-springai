package com.davidparry.factory.adapter.improvement;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.beans.factory.annotation.Autowired;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The {@code factory-improvement} agent run by Embabel on a stopped pass: triage, then drafts and
 * reviews in Embabel's repeat-until-acceptable loop, each on the decision role's scripted model.
 */
@ScriptedFactoryTest
class ImprovementAgentTest {

    private static final String TRIAGE = """
            {"agent":"design.components","verdict":"partial","changeKind":"pack",\
            "suggestion":"The draft leaves out the tax rule."}""";

    private static final String DRAFT = """
            {"suggestion":"Name the tax rule.","files":[{"path":\
            "factory-core/src/main/resources/prompts/design.components.jinja","content":"Name every tax rule."}]}""";

    private static final String OUTSIDE = """
            {"suggestion":"Change the build.","files":[{"path":"pom.xml","content":"<project/>"}]}""";

    @Autowired
    AgentImprovementWorkflow workflow;

    @Autowired
    ScriptedModels.Scripts scripts;

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void anAcceptedDraftBecomesThePacksChange() {
        decision().respondsWith(TRIAGE).respondsWith(DRAFT)
                .respondsWith("{\"accepted\":true,\"suggestion\":\"Names the rule the run missed.\"}");

        Decision decision = this.workflow.decide(pass(), turns());

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().agent()).isEqualTo("design.components");
        assertThat(decision.judgment().verdict()).isEqualTo(Verdict.PARTIAL);
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.PACK);
        assertThat(decision.judgment().suggestion()).isEqualTo("Names the rule the run missed.");
        assertThat(decision.judgment().edits()).singleElement().satisfies(edit -> assertThat(edit.path())
                .isEqualTo("factory-core/src/main/resources/prompts/design.components.jinja"));
        assertThat(decision().recordedPrompts()).as("triage, one draft and its review").hasSize(3)
                .allSatisfy(prompt -> assertThat(prompt.getContents()).doesNotContain("Current date"));
        assertThat(decision().recordedPrompts().getFirst().getContents()).contains("draft: tax-free invoices")
                .doesNotContain("an earlier triage");
    }

    @Test
    void aDraftOutsideTheAllowlistIsDraftedOnceMoreWithItsRejection() {
        decision().respondsWith(TRIAGE).respondsWith(OUTSIDE)
                .respondsWith("{\"accepted\":true,\"suggestion\":\"Fine.\"}").respondsWith(DRAFT)
                .respondsWith("{\"accepted\":true,\"suggestion\":\"Names the rule.\"}");

        Decision decision = this.workflow.decide(pass(), turns());

        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.PACK);
        assertThat(decision().recordedPrompts()).hasSize(5);
        assertThat(decision().recordedPrompts().get(3).getContents())
                .contains("The previous draft was rejected: The files are not an allowlisted pack change for "
                        + "design.components.");
    }

    @Test
    void draftsTheReviewNeverAcceptsLeaveAnInstructionThatIsNotPublished() {
        decision().respondsWith(TRIAGE).respondsWith(DRAFT)
                .respondsWith("{\"accepted\":false,\"suggestion\":\"It names the wrong rule.\"}").respondsWith(DRAFT)
                .respondsWith("{\"accepted\":false,\"suggestion\":\"Still the wrong rule.\"}");

        Decision decision = this.workflow.decide(pass(), turns());

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().edits()).isNotEmpty();
    }

    @Test
    void aTriageThatFailsKeepsAJudgmentOnThePassesFirstAgent() {
        decision().fails(new NonTransientAiException("401 - unauthorized"));

        Decision decision = this.workflow.decide(pass(), turns());

        assertThat(decision.judgment().agent()).isEqualTo("readiness");
        assertThat(decision.judgment().verdict()).isEqualTo(Verdict.MISSED);
        assertThat(decision.judgment().suggestion()).startsWith("Triage could not read this pass");
    }

    private ScriptedChatModel decision() {
        return this.scripts.of(ModelProvider.OLLAMA);
    }

    private static LeasedPass pass() {
        return new LeasedPass(UUID.randomUUID(), new WorkId("billing-1"), RunStatus.FAILED, "status: failed");
    }

    private static List<ReplayTurn> turns() {
        return List.of(new ReplayTurn(1, "readiness", 1, null, "decision-model", TurnKind.MODEL, "reply: ready"),
                new ReplayTurn(2, "design.components", 1, null, "design-model", TurnKind.MODEL,
                        "draft: tax-free invoices"),
                new ReplayTurn(3, "improvement.triage", 1, null, "decision-model", TurnKind.MODEL, "an earlier triage"));
    }
}
