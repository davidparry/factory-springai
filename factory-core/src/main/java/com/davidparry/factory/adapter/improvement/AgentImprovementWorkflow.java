package com.davidparry.factory.adapter.improvement;

import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.embabel.agent.api.invocation.AgentInvocation;
import com.embabel.agent.core.AgentPlatform;

import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;

/**
 * Judges a leased pass by running the {@link ImprovementAgent} on its replay, on the worker's
 * thread. An agent process that fails keeps a judgment that says so, on the first factory agent the
 * replay names.
 */
public final class AgentImprovementWorkflow implements ImprovementWorkflow {

    private static final Logger log = LoggerFactory.getLogger(AgentImprovementWorkflow.class);

    private final AgentPlatform platform;

    public AgentImprovementWorkflow(AgentPlatform platform) {
        this.platform = Objects.requireNonNull(platform, "platform");
    }

    @Override
    public Decision decide(LeasedPass pass, List<ReplayTurn> turns) {
        String fallback = fallback(turns);
        try {
            return AgentInvocation.create(this.platform, Decision.class)
                    .invoke(new ImprovementCase(pass.id().toString(), transcript(turns, pass.metrics()), fallback));
        }
        catch (RuntimeException ex) {
            log.warn("the improvement agent failed on pass {} ({})", pass.id(), ex.toString());
            return ImprovementSteps.keep(fallback, Verdict.MISSED, ChangeKind.INSTRUCTION,
                    "The improvement agent could not judge this pass: " + ex.getClass().getSimpleName());
        }
    }

    /** The replay's turns as text, oldest first, with the metrics snapshot. */
    static String transcript(List<ReplayTurn> turns, String metrics) {
        StringBuilder out = new StringBuilder();
        for (ReplayTurn turn : turns) {
            if (turn.kind() == TurnKind.JUDGMENT || improvementAgent(turn.agent())) {
                continue;
            }
            out.append(turn.kind()).append(" agent=").append(turn.agent()).append(" attempt=").append(turn.attempt())
                    .append(" model=").append(turn.model()).append('\n').append(turn.payload()).append("\n\n");
        }
        if (metrics != null && !out.toString().contains(metrics)) {
            out.append("METRICS\n").append(metrics).append('\n');
        }
        return out.toString();
    }

    /** The first factory agent the replay names, or {@code screen} when only the screen ran. */
    static String fallback(List<ReplayTurn> turns) {
        for (ReplayTurn turn : turns) {
            if (turn.agent() != null && !turn.agent().isBlank() && !improvementAgent(turn.agent())
                    && turn.kind() != TurnKind.JUDGMENT && turn.kind() != TurnKind.METRICS
                    && turn.kind() != TurnKind.SCREEN) {
                return turn.agent();
            }
        }
        return "screen";
    }

    private static boolean improvementAgent(String agent) {
        return agent != null && agent.startsWith("improvement.");
    }
}
