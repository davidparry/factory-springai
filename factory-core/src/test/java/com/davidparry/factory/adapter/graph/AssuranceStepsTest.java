package com.davidparry.factory.adapter.graph;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.assurance.Assurance;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.adapter.agent.DefaultAgentCatalog;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.assurance.OptionBrief;
import com.davidparry.factory.domain.assurance.OptionScore;
import com.davidparry.factory.domain.assurance.OptionScores;
import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.Selection;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.design.ApplicationReader;

import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.MemoryJobs;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.PublicationPolicy;
import com.davidparry.factory.domain.readiness.RequirementsOutcome;
import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

/** The security checkpoint and the option selection, as the route hands them to the step. */
class AssuranceStepsTest {

    private static final Clock CLOCK = Clock.systemUTC();

    private static final SecurityEvidence SCANNED = new SecurityEvidence("dependencies: none", List.of());

    private final List<String> read = new ArrayList<>();

    private final RunBoard board = new RunBoard(new InMemoryMemoryStore(CLOCK), JsonFixtures.codec(),
            new WorkId("REQ-7"));

    @Test
    void onlyTheSecurityAndSelectionAgentsRunHere() {
        assertThat(AssuranceSteps.runs(AgentId.SECURITY_REVIEW)).isTrue();
        assertThat(AssuranceSteps.runs(AgentId.ARCHITECTURE_SELECT)).isTrue();
        assertThat(AssuranceSteps.runs(AgentId.READINESS)).isFalse();
    }

    @Test
    void theBaselineReadsTheRepositoryAndTheDesignCheckpointDoesNot() {
        AssuranceSteps steps = steps();

        steps.attempt(checkpoint(SecurityReport.BASELINE), AttemptContext.first(AssuredRoute.key(
                SecurityReport.BASELINE, 1)));
        steps.attempt(checkpoint(SecurityReport.DESIGN), AttemptContext.first(AssuredRoute.key(
                SecurityReport.DESIGN, 1)));
        steps.attempt(checkpoint(SecurityReport.ACCEPTANCE), AttemptContext.first(AssuredRoute.key(
                SecurityReport.ACCEPTANCE, 1)));

        assertThat(this.read).containsExactly(SecurityReport.BASELINE, SecurityReport.ACCEPTANCE);
        assertThat(AssuredRoute.report(this.board, SecurityReport.BASELINE, 1)).isPresent();
        assertThat(this.board.succeeded(AssuredRoute.key(SecurityReport.BASELINE, 1)).orElseThrow().attempt()
                .outputType()).isEqualTo(JsonFixtures.codec().typeOf(SecurityReport.class));
    }

    @Test
    void aReviewTheAgentRecordedIsReplacedByTheReport() {
        AttemptContext attempt = AttemptContext.first(AssuredRoute.key(SecurityReport.BASELINE, 1));
        this.board.recordSuccess(attempt, AgentId.SECURITY_REVIEW,
                new SecurityReview("reviewed", 0.9, List.of(), List.of(), List.of()));

        steps().attempt(checkpoint(SecurityReport.BASELINE), attempt);

        assertThat(AssuredRoute.report(this.board, SecurityReport.BASELINE, 1).orElseThrow().checkpoint())
                .isEqualTo(SecurityReport.BASELINE);
        assertThat(this.board.attempts().stream().filter(recorded -> recorded.attempt().succeeded()
                && recorded.attempt().step().equals(attempt.step().value())).count()).isEqualTo(1);
    }

    @Test
    void theSelectionKeepsTheOptionBothReviewsScore() {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)),
                AgentId.DESIGN_COMPONENTS, ComponentDraft.named("ledger", "Ledger"));
        this.board.recordSuccess(AttemptContext.first(AssuredRoute.key(SecurityReport.ALTERNATIVES, 1)),
                AgentId.SECURITY_REVIEW, SecurityReport.of(SecurityReport.ALTERNATIVES,
                        new SecurityReview("scored", 0.9, List.of(), List.of(),
                                List.of(new OptionScore("ledger", 80, "fits")))));

        Selection selection = (Selection) steps().attempt(new FactoryRoute.Step<>(
                StepKey.of(AgentId.ARCHITECTURE_SELECT, 1), AgentId.ARCHITECTURE_SELECT,
                new OptionBrief("the options"), OptionBrief.class, Selection.class),
                AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SELECT, 1)));

        assertThat(selection.chosen()).isEqualTo(ComponentDraft.PRIMARY);
        assertThat(selection.none()).isFalse();
        assertThat(selection.ranked().getFirst().security()).isEqualTo(80);
        assertThat(this.board.succeeded(StepKey.of(AgentId.ARCHITECTURE_SELECT, 1)).orElseThrow().attempt()
                .outputType()).isEqualTo(JsonFixtures.codec().typeOf(Selection.class));
    }

    @Test
    void aScoreThatNamesAComponentIsReadAsItsOption() throws Exception {
        ComponentDraft draft = ComponentDraft.named("ledger", "Ledger");
        OptionScores design = new OptionScores(List.of(new OptionScore("ledger", 80, "fits")));
        SecurityReview security = new SecurityReview("scored", 0.9,
                List.of(new SecurityFinding("auth", "low", "open", "file", "close it", "Ledger"),
                        new SecurityFinding("auth", "low", "whole", "file", "close it", "")),
                List.of(), List.of(new OptionScore("Ledger", 70, "fits")));

        assertThat(OptionNames.aligned(draft, design).scores().getFirst().option()).isEqualTo(ComponentDraft.PRIMARY);
        SecurityReview aligned = OptionNames.aligned(draft, security);
        assertThat(aligned.options().getFirst().option()).isEqualTo(ComponentDraft.PRIMARY);
        assertThat(aligned.findings().getFirst().subject()).isEqualTo(ComponentDraft.PRIMARY);
        assertThat(aligned.findings().get(1).subject()).isEmpty();
        ComponentDraft shared = new ComponentDraft(draft.components(), "one",
                List.of(new ComponentDraft.Alternative("copy", draft.components(), "same")));
        assertThat(OptionNames.resolve(shared, "ledger")).isEqualTo("ledger");
        assertThat(OptionNames.resolve(draft, "primary")).isEqualTo("primary");
        assertThat(OptionNames.resolve(draft, "missing")).isEqualTo("missing");
        assertThat(OptionNames.resolve(draft, "Ledger")).isEqualTo(ComponentDraft.PRIMARY);
        var constructor = OptionNames.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance();
    }

    @Test
    void scoresTheAgentRecordedAreReplacedByTheSelection() {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)),
                AgentId.DESIGN_COMPONENTS, ComponentDraft.named("ledger", "Ledger"));
        this.board.recordSuccess(AttemptContext.first(AssuredRoute.key(SecurityReport.ALTERNATIVES, 1)),
                AgentId.SECURITY_REVIEW, SecurityReport.of(SecurityReport.ALTERNATIVES,
                        new SecurityReview("scored", 0.9, List.of(), List.of(),
                                List.of(new OptionScore(ComponentDraft.PRIMARY, 80, "fits")))));
        AttemptContext attempt = AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SELECT, 1));
        this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_SELECT,
                new OptionScores(List.of(new OptionScore(ComponentDraft.PRIMARY, 80, "fits"))));

        Selection selection = (Selection) steps().attempt(new FactoryRoute.Step<>(
                StepKey.of(AgentId.ARCHITECTURE_SELECT, 1), AgentId.ARCHITECTURE_SELECT,
                new OptionBrief("the options"), OptionBrief.class, Selection.class), attempt);

        assertThat(selection.chosen()).isEqualTo(ComponentDraft.PRIMARY);
        assertThat(this.board.output(this.board.succeeded(attempt.step()).orElseThrow(), Selection.class).chosen())
                .isEqualTo(ComponentDraft.PRIMARY);
    }

    private FactoryRoute.Step<AssuredRoute.Checkpoint, SecurityReport> checkpoint(String name) {
        return new FactoryRoute.Step<>(AssuredRoute.key(name, 1), AgentId.SECURITY_REVIEW,
                new AssuredRoute.Checkpoint(name, "the work"), AssuredRoute.Checkpoint.class, SecurityReport.class);
    }

    private AssuranceSteps steps() {
        Agent<OptionBrief, OptionScores> select = new Agent<>() {
            @Override
            public AgentId id() {
                return AgentId.ARCHITECTURE_SELECT;
            }

            @Override
            public Class<OptionBrief> inputType() {
                return OptionBrief.class;
            }

            @Override
            public Class<OptionScores> outputType() {
                return OptionScores.class;
            }

            @Override
            public OptionScores run(OptionBrief input, AgentSession session) {
                return new OptionScores(List.of(new OptionScore(ComponentDraft.PRIMARY, 80, "fits")));
            }
        };
        Assurance assurance = Assurance.returning((checkpoint, evidence) -> {
            if (evidence != SecurityEvidence.NONE) {
                read.add(checkpoint);
            }
            return SecurityReport.of(checkpoint, new SecurityReview("reviewed", 0.9, List.of(), List.of(),
                    List.of()));
        });
        SessionRepositories repositories = new SessionRepositories() {
            @Override
            public java.util.Optional<String> prepare(com.davidparry.factory.domain.memory.BoardView board) {
                return java.util.Optional.empty();
            }

            @Override
            public SecurityEvidence securityEvidence(com.davidparry.factory.domain.memory.BoardView board) {
                return SCANNED;
            }
        };
        var wiring = new GraphRunDriver.Wiring(new DefaultAgentCatalog(List.of(select)), runner(),
                RunLimits.defaults(), CLOCK, new RunObserver() { }, RunMemory.none(), work -> { }, new PromptScreen(),
                RunNotice.none(), RunArchive.none(), new KillSwitch(false), HumanGate.none(CLOCK),
                RequirementsOutcome.none(), repositories, ApplicationReader.NONE, Path.of("."),
                PublicationPolicy.everyContext(), MemoryJobs.none(), assurance);
        return new AssuranceSteps(wiring, this.board, List.of(new ContextId("general")));
    }

    private static StepRunner runner() {
        return new StepRunner(failure -> failure instanceof StepFailureException step ? step.failure()
                : new StepFailure.Fatal("unexpected", ""), RetryPolicy.defaults(), CLOCK, pause -> { });
    }
}
