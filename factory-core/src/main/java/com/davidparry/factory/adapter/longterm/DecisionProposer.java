package com.davidparry.factory.adapter.longterm;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.embabel.agent.core.AgentProcess;
import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.domain.readiness.ReadinessVerdict;

/**
 * The run's newest readiness verdict becomes a proposition that fades: it records what was decided,
 * which matters less as the product moves on. It mentions the work it judged, so DICE weighs a later
 * verdict on that work against it.
 */
public final class DecisionProposer implements Proposer {

    static final String REQUIREMENTS = "Requirements";

    private final double importance;

    private final double decay;

    /**
     * @param importance how much a verdict counts for against other propositions, in [0, 1]
     * @param decay how fast its confidence fades, in [0, 1]
     */
    public DecisionProposer(double importance, double decay) {
        this.importance = importance;
        this.decay = decay;
    }

    @Override
    public List<Proposition> propose(AgentProcess process, String context, Instant now) {
        ReadinessVerdict verdict = process.last(ReadinessVerdict.class);
        if (verdict == null || verdict.status() == null) {
            return List.of();
        }
        String work = process.getId();
        EntityMention judged = new EntityMention(work, REQUIREMENTS, "readiness:" + work, MentionRole.SUBJECT, Map.of());
        return List.of(Proposition.create(UUID.randomUUID().toString(), context, describe(work, verdict),
                List.of(judged), Math.clamp(verdict.confidence(), 0.0, 1.0), this.decay, this.importance,
                "The readiness agent judged run " + work, List.of(work), now, now, now, PropositionStatus.ACTIVE, 0,
                List.of(), 0, Map.of(), null, null, List.of(), now, now, false));
    }

    private static String describe(String work, ReadinessVerdict verdict) {
        String text = String.format(Locale.ROOT, "Requirements %s were judged %s with confidence %.2f", work,
                verdict.status(), verdict.confidence());
        return verdict.missing().isEmpty() ? text + "." : text + "; missing: " + String.join(", ", verdict.missing()) + ".";
    }
}
