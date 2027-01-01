package com.davidparry.factory.adapter.graph;

import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureSurvey;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunBoard;

/** The survey step: it reuses a picture whose source has not changed, and screens a new one. */
final class SurveySteps {

    private final GraphRunDriver.Wiring wiring;

    private final RunBoard board;

    private final List<ContextId> contexts;

    SurveySteps(GraphRunDriver.Wiring wiring, RunBoard board, List<ContextId> contexts) {
        this.wiring = wiring;
        this.board = board;
        this.contexts = contexts;
    }

    /**
     * Opens the repository and records the picture already stored when its source fingerprint still
     * matches. The model runs only when the fingerprint changed, or there is no picture yet. No
     * repository records an empty picture. A checkout the git server refuses is a clarification,
     * and this step is not recorded, so the next pass asks and then tries again.
     */
    ArchitectureBrief attempt(AttemptContext attempt) {
        Optional<String> blocked = this.wiring.repositories().open(this.board.view());
        if (blocked.isPresent()) {
            int round = FactoryRoute.verdicts(this.board).size() + 1;
            ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 1,
                    List.of(blocked.get()), List.of(), blocked.get());
            this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, round)), AgentId.READINESS,
                    verdict);
            this.board.recordDecision(AgentId.READINESS, verdict);
            return new ArchitectureBrief("");
        }
        Optional<ArchitectureBrief> reused = this.wiring.repositories().surveyed(this.board.view());
        if (reused.isPresent()) {
            screen(reused.get().narrative());
            this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_SURVEY, reused.get());
            return reused.get();
        }
        Optional<String> input = this.wiring.repositories().surveyInput(this.board.view());
        if (input.isEmpty()) {
            ArchitectureBrief none = new ArchitectureBrief("");
            this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_SURVEY, none);
            return none;
        }
        RunBudget budget = RunBudget.of(this.wiring.limits().maxTokens()).spend(this.board.tokensSpent());
        Agent<ArchitectureSurvey, ArchitectureBrief> agent = this.wiring.catalog()
                .require(AgentId.ARCHITECTURE_SURVEY, ArchitectureSurvey.class, ArchitectureBrief.class);
        ArchitectureBrief written = agent.run(new ArchitectureSurvey(input.get()),
                new AgentSession(this.board.work(), budget, attempt, this.contexts));
        String narrative = written == null ? "" : written.narrative();
        screen(narrative);
        ArchitectureBrief stored = this.wiring.repositories().acceptSurvey(this.board.view(), narrative);
        this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_SURVEY, stored);
        return stored;
    }

    /**
     * The survey's narrative goes ahead of the requirements in every later prompt, and the model
     * wrote it from the repository's own files, so the screen reads it before it is kept. It is not
     * a requirement, so falling outside the readiness scope does not stop it. An injection, a
     * harmful request or a screen that cannot judge fails the step.
     */
    private void screen(String narrative) {
        Optional<ReasonCode> refused = this.wiring.screen().inspect(narrative).filter(RunPass.SCREENED::contains);
        if (refused.isPresent()) {
            throw new StepFailureException(new StepFailure.Fatal(refused.get(),
                    "the screen refused the architecture survey's narrative"));
        }
    }
}
