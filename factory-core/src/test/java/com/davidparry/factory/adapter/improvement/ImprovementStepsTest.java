package com.davidparry.factory.adapter.improvement;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.improvement.ImprovementSteps.Draft;
import com.davidparry.factory.adapter.improvement.ImprovementSteps.DraftFile;
import com.davidparry.factory.adapter.improvement.ImprovementSteps.DraftLoop;
import com.davidparry.factory.adapter.improvement.ImprovementSteps.Review;
import com.davidparry.factory.adapter.improvement.ImprovementSteps.Triage;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

/** Triage, draft and review on scripted replies, without Embabel's loop. */
class ImprovementStepsTest {

    private static final ImprovementCase PASS = new ImprovementCase("pass-1", "MODEL design.components", "screen");

    private static final String CONFIG = "factory-app/src/main/resources/application.yml";

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    private final ImprovementSteps steps = new ImprovementSteps(this.store);

    @Test
    void aTriageThatNamesNoFactoryAgentKeepsTheJudgmentOnTheFallback() {
        for (Triage triage : Arrays.asList(null, new Triage(null, "missed", "pack", "Fix it."),
                new Triage(" ", "missed", "pack", "Fix it."), new Triage("improvement.draft", "missed", "pack", "Fix it."))) {
            Decision decision = this.steps.judge(PASS, new Replies().with(AgentId.IMPROVEMENT_TRIAGE, triage),
                    DraftLoop.upTo(2));

            assertThat(decision.judgment()).extracting(Judgment::agent, Judgment::verdict, Judgment::changeKind,
                    Judgment::suggestion).containsExactly("screen", Verdict.MISSED, ChangeKind.INSTRUCTION,
                            "Triage did not name an agent.");
        }
    }

    @Test
    void aVerdictAndAChangeKindTriageCannotSpellAreMissedAndAnInstruction() {
        Replies replies = new Replies().with(AgentId.IMPROVEMENT_TRIAGE,
                new Triage("design.components", "sideways", "rewrite", "Name the components."));

        Decision decision = this.steps.judge(PASS, replies, DraftLoop.upTo(2));

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment()).extracting(Judgment::agent, Judgment::verdict, Judgment::changeKind,
                Judgment::suggestion).containsExactly("design.components", Verdict.MISSED, ChangeKind.INSTRUCTION,
                        "Name the components.");
        assertThat(replies.messages).hasSize(1);
    }

    @Test
    void aDraftThatFailsKeepsTheJudgmentAsAnInstruction() {
        Replies replies = new Replies()
                .with(AgentId.IMPROVEMENT_TRIAGE, new Triage("design.components", "partial", "pack", "Fix it."))
                .with(AgentId.IMPROVEMENT_DRAFT, new IllegalStateException("the model is down"));

        Decision decision = this.steps.judge(PASS, replies, DraftLoop.upTo(2));

        assertThat(decision.judgment()).extracting(Judgment::verdict, Judgment::changeKind, Judgment::suggestion)
                .containsExactly(Verdict.PARTIAL, ChangeKind.INSTRUCTION,
                        "The improvement workflow could not draft this pass: IllegalStateException");
    }

    @Test
    void aConfigurationDraftWithNoFilesIsRedraftedWithTheAgentsEarlierJudgments() {
        var pass = this.store.open(new WorkId("work-0"), Instant.parse("2026-12-01T09:00:00Z"));
        this.store.saveJudgment(pass, new Judgment("design.components", Verdict.MET, ChangeKind.PACK,
                "Ask for the component list.", List.of(), null));
        Replies replies = new Replies()
                .with(AgentId.IMPROVEMENT_TRIAGE,
                        new Triage("design.components", "missed", "configuration", "Raise the step limit."))
                .with(AgentId.IMPROVEMENT_DRAFT, new Draft("Nothing to change.", null),
                        new Draft("Raise the limit.", List.of(new DraftFile(CONFIG, "factory:\n  steps: 12\n"))))
                .with(AgentId.IMPROVEMENT_REVIEW, new Review(true, null), new Review(true, "Raises the limit."));

        Decision decision = this.steps.judge(PASS, replies, DraftLoop.upTo(2));

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment()).extracting(Judgment::changeKind, Judgment::suggestion, Judgment::edits)
                .containsExactly(ChangeKind.CONFIGURATION, "Raises the limit.",
                        List.of(new FileEdit(CONFIG, "factory:\n  steps: 12\n")));
        assertThat(replies.messages.get(1)).contains(
                "Allowed paths: an application yml file under factory-app/src/main/resources/",
                "Earlier judgments of this agent:\nmet pack\nAsk for the component list.\n");
        assertThat(replies.messages.get(2)).contains("Files: none\n");
        assertThat(replies.messages.get(3)).contains("The previous draft was rejected: The files are not an "
                + "allowlisted configuration change for design.components.");
    }

    @Test
    void aDraftNoReviewCheckedIsAnInstructionWithTheDraftsSuggestionOrElseTriages() {
        Replies replies = new Replies()
                .with(AgentId.IMPROVEMENT_TRIAGE, new Triage("design.components", "missed", "pack", "Fix the prompt."),
                        new Triage("design.components", "missed", "pack", "Fix the prompt."))
                .with(AgentId.IMPROVEMENT_DRAFT, new Draft("Name each component.", List.of()), new Draft(" ", null));
        DraftLoop unchecked = (draft, check) -> draft.apply(null);

        Decision drafted = this.steps.judge(PASS, replies, unchecked);
        Decision blank = this.steps.judge(PASS, replies, unchecked);

        assertThat(drafted.accepted()).isFalse();
        assertThat(drafted.judgment()).extracting(Judgment::changeKind, Judgment::suggestion)
                .containsExactly(ChangeKind.INSTRUCTION, "Name each component.");
        assertThat(blank.judgment().suggestion()).isEqualTo("Fix the prompt.");
    }

    @Test
    void onlyAPublishableChangeHasPathsToMatch() {
        List<FileEdit> config = List.of(new FileEdit(CONFIG, "factory: {}\n"));
        List<FileEdit> pack = List.of(new FileEdit(ImprovementSteps.PROMPTS + "design.components.jinja", "Name them."));

        List<FileEdit> system = List.of(
                new FileEdit(ImprovementSteps.PROMPTS + "design.components.system.jinja", "Name them."));
        List<FileEdit> another = List.of(new FileEdit(ImprovementSteps.PROMPTS + "design.risks.system.jinja", "Rank."));

        assertThat(ImprovementSteps.pathsMatch("design.components", ChangeKind.PACK, pack)).isTrue();
        assertThat(ImprovementSteps.pathsMatch("design.components", ChangeKind.PACK, system)).isTrue();
        assertThat(ImprovementSteps.pathsMatch("design.components", ChangeKind.PACK, another)).isFalse();
        assertThat(ImprovementSteps.pathsMatch("design.components", ChangeKind.CONFIGURATION, config)).isTrue();
        assertThat(ImprovementSteps.pathsMatch("design.components", ChangeKind.CONFIGURATION, pack)).isFalse();
        assertThat(ImprovementSteps.pathsMatch("design.components", ChangeKind.INSTRUCTION, pack)).isFalse();
        assertThat(ImprovementSteps.pathsMatch("design.components", ChangeKind.NONE, config)).isFalse();
    }

    /** Each agent's replies in order; a reply that is an exception is thrown instead. */
    private static final class Replies implements ImprovementSteps.Model {

        private final Map<AgentId, Iterator<Object>> replies = new HashMap<>();

        private final List<String> messages = new ArrayList<>();

        Replies with(AgentId agent, Object... answers) {
            this.replies.put(agent, Arrays.asList(answers).iterator());
            return this;
        }

        @Override
        public <T> T ask(AgentId agent, Class<T> type, String message) {
            this.messages.add(message);
            Object reply = this.replies.get(agent).next();
            if (reply instanceof RuntimeException failure) {
                throw failure;
            }
            return type.cast(reply);
        }
    }
}
