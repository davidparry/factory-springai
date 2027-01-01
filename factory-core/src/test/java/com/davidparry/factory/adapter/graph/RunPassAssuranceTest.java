package com.davidparry.factory.adapter.graph;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.agent.DefaultAgentCatalog;
import com.davidparry.factory.adapter.assurance.Assurance;
import com.davidparry.factory.adapter.assurance.AssuranceBoard;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.assurance.Assured;
import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.design.ApplicationReader;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.RequirementsOutcome;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.MemoryJobs;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.PublicationPolicy;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class RunPassAssuranceTest {

    private static final Clock CLOCK = Clock.systemUTC();

    @Test
    void anAssuredRunExecutesTheSecurityCheckpoint() {
        WorkId work = new WorkId("REQ-7");
        RunBoard board = new RunBoard(new InMemoryMemoryStore(CLOCK), JsonFixtures.codec(), work);
        board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", "Must do X. AC-1: X happens.")));
        board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)),
                AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief("surveyed"));
        AssuranceBoard.record(board, JsonFixtures.codec(), Assured.CURRENT);
        Assurance assurance = Assurance.returning((checkpoint, evidence) -> SecurityReport.of(checkpoint,
                new SecurityReview("clear", 0.9, List.of(), List.of(), List.of())));
        SessionRepositories repositories = new SessionRepositories() {
            @Override
            public Optional<String> prepare(com.davidparry.factory.domain.memory.BoardView view) {
                return Optional.empty();
            }

            @Override
            public SecurityEvidence securityEvidence(com.davidparry.factory.domain.memory.BoardView view) {
                return SecurityEvidence.NONE;
            }
        };
        var wiring = new GraphRunDriver.Wiring(new DefaultAgentCatalog(List.of()), runner(), RunLimits.defaults(), CLOCK,
                new RunObserver() { }, RunMemory.none(), workId -> { }, new PromptScreen(), RunNotice.none(),
                RunArchive.none(), new KillSwitch(false), HumanGate.none(CLOCK), RequirementsOutcome.none(),
                repositories, ApplicationReader.NONE, Path.of("."), PublicationPolicy.everyContext(), MemoryJobs.none(),
                assurance);
        RunPass pass = new RunPass(wiring, board, new RunRequest(work, List.of(new ContextId("general"))),
                Optional.empty(), () -> { });

        pass.reroute();
        assertThat(pass.route().step().agent()).isEqualTo(AgentId.SECURITY_REVIEW);
        pass.step(work.value());

        assertThat(AssuredRoute.report(board, SecurityReport.BASELINE, 1)).isPresent();
    }

    @Test
    void aCriticalProposalWaitsForAPersonWhenAutoApproveIsOff() {
        WorkId work = new WorkId("REQ-8");
        RunBoard board = new RunBoard(new InMemoryMemoryStore(CLOCK), JsonFixtures.codec(), work);
        board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", "Must do X. AC-1: X happens.")));
        board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)),
                AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief("surveyed"));
        AssuranceBoard.record(board, JsonFixtures.codec(), Assured.CURRENT);
        AssuranceBoard.record(board, JsonFixtures.codec(),
                new com.davidparry.factory.domain.assurance.SecurityReviewPolicy(false));
        board.recordSuccess(AttemptContext.first(AssuredRoute.key(SecurityReport.BASELINE, 1)),
                AgentId.SECURITY_REVIEW, SecurityReport.of(SecurityReport.BASELINE, new SecurityReview("exposed", 0.9,
                        List.of(new com.davidparry.factory.domain.assurance.SecurityFinding("data", "critical",
                                "logged", "card", "drop it", "")),
                        List.of(), List.of(),
                        List.of(new com.davidparry.factory.domain.assurance.SecurityProposal("logged", "critical",
                                "drop it", "Drop the card.")))));
        SessionRepositories repositories = new SessionRepositories() {
            @Override
            public Optional<String> prepare(com.davidparry.factory.domain.memory.BoardView view) {
                return Optional.empty();
            }

            @Override
            public SecurityEvidence securityEvidence(com.davidparry.factory.domain.memory.BoardView view) {
                return SecurityEvidence.NONE;
            }
        };
        var wiring = new GraphRunDriver.Wiring(new DefaultAgentCatalog(List.of()), runner(), RunLimits.defaults(), CLOCK,
                new RunObserver() { }, RunMemory.none(), workId -> { }, new PromptScreen(), RunNotice.none(),
                RunArchive.none(), new KillSwitch(false), HumanGate.none(CLOCK), RequirementsOutcome.none(),
                repositories, ApplicationReader.NONE, Path.of("."), PublicationPolicy.everyContext(), MemoryJobs.none(),
                Assurance.NONE);
        RunPass pass = new RunPass(wiring, board, new RunRequest(work, List.of(new ContextId("general"))),
                Optional.empty(), () -> { });

        pass.reroute();

        assertThat(pass.route().node()).isEqualTo(FactoryRoute.ESCALATE);
        assertThat(pass.route().reason()).isEqualTo("security-proposal");
    }

    private static StepRunner runner() {
        return new StepRunner(failure -> failure instanceof StepFailureException step ? step.failure()
                : new StepFailure.Fatal("unexpected", ""), RetryPolicy.defaults(), CLOCK, pause -> { });
    }
}
