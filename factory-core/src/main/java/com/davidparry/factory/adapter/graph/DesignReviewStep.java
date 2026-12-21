package com.davidparry.factory.adapter.graph;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.DesignReviewBrief;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.run.RunBoard;

/**
 * An attempt at the design review, which reads the newest component draft and task plan against the
 * requirements and the product the run changes, and writes nothing. When this run wrote no
 * requirement in a checkout, there is no code for the design to fit, so it approves without the
 * model. Its findings can quote the client's code and go into later prompts, so the screen reads them
 * first; an injection, a harmful request or a screen that cannot judge takes the review back and
 * fails the step, which the pass then escalates. On the last round, a review that still asks for
 * changes is marked final for a person to decide.
 */
final class DesignReviewStep {

    private final GraphRunDriver.Wiring wiring;

    private final RunBoard board;

    private final List<ContextId> contexts;

    DesignReviewStep(GraphRunDriver.Wiring wiring, RunBoard board, List<ContextId> contexts) {
        this.wiring = Objects.requireNonNull(wiring, "wiring");
        this.board = Objects.requireNonNull(board, "board");
        this.contexts = List.copyOf(contexts);
    }

    /** One attempt at {@code step}, whose input is the brief the route gave it. */
    @Nullable
    DesignReview attempt(FactoryRoute.Step<?, ?> step, AttemptContext attempt) {
        if (this.wiring.repositories().written(this.board.view()).isEmpty()) {
            return succeeded(attempt, new DesignReview(DesignReview.APPROVED, List.of(), false));
        }
        RunBudget budget = RunBudget.of(this.wiring.limits().maxTokens()).spend(this.board.tokensSpent());
        DesignReview review = this.wiring.catalog()
                .require(AgentId.ARCHITECTURE_DESIGN_REVIEW, DesignReviewBrief.class, DesignReview.class)
                .run((DesignReviewBrief) step.input(), new AgentSession(this.board.work(), budget, attempt,
                        this.contexts));
        if (review == null) {
            return null;
        }
        Optional<ReasonCode> refused = this.wiring.screen()
                .inspect(review.findings().stream().map(DesignReview.Finding::note).collect(Collectors.joining("\n")))
                .filter(RunPass.SCREENED::contains);
        if (refused.isPresent()) {
            this.board.takeBackSuccess(attempt);
            throw new StepFailureException(new StepFailure.Fatal(refused.get(),
                    "the screen refused the design review's findings"));
        }
        succeeded(attempt, review);
        if (review.approved() || step.key().round() < this.wiring.limits().maxDesignReviewRounds()) {
            return review;
        }
        DesignReview last = review.marked(true);
        this.board.replaceSuccess(attempt, AgentId.ARCHITECTURE_DESIGN_REVIEW, last);
        return last;
    }

    /** Records {@code value} as the attempt's success, unless the agent recorded one already. */
    private DesignReview succeeded(AttemptContext attempt, DesignReview value) {
        if (this.board.succeeded(attempt.step()).isEmpty()) {
            this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_DESIGN_REVIEW, value);
        }
        return value;
    }
}
