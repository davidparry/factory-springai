package com.davidparry.factory.domain.episodic;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * What one step of a finished run did and how it ended, kept so that a later step like it may learn
 * from it. Its {@link #id()} is the digest of where it came from, so recording it again adds nothing.
 *
 * @param scope whose memory it is
 * @param contractVersion the contract version of the agent's pack when the run ended
 * @param step the step's key, such as {@code readiness#2}
 * @param firstAttempt the number of the step's first attempt
 * @param lastAttempt the number of its last attempt
 * @param failureClass the newest failure among its attempts as {@code kind:reason}, such as
 *        {@code semantic:invalid-output}: on a success, the failure it recovered from; {@code null}
 *        when no attempt failed
 * @param evidence the board entries that show it, by sequence, ascending: its attempts, the output its
 *        success wrote, the decisions a person made on it, and the run's final status
 * @param summary what its attempts did, at most {@link #SUMMARY_LIMIT} characters
 * @param lesson what a person said of the step, or else what its newest failure explained, at most
 *        {@link #LESSON_LIMIT} characters; {@code null} for neither
 * @param contexts the memory contexts the run published to, where the episode applies
 * @param endedAt when the run ended
 */
public record Episode(MemoryScope scope, AgentId agent, int contractVersion, WorkId work, StepKey step,
        int firstAttempt, int lastAttempt, EpisodeOutcome outcome, String failureClass, List<Long> evidence,
        String summary, String lesson, List<ContextId> contexts, Instant endedAt) {

    public static final int SUMMARY_LIMIT = 400;

    public static final int LESSON_LIMIT = 400;

    public static final int FAILURE_CLASS_LIMIT = 200;

    /** The order a query returns: the newest first, then by id among episodes that ended together. */
    public static final Comparator<Episode> NEWEST_FIRST = Comparator.comparing(Episode::endedAt).reversed()
            .thenComparing(Episode::id);

    public Episode {
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(agent, "agent");
        if (contractVersion < 1) {
            throw new IllegalArgumentException("A contract version starts at 1, not " + contractVersion);
        }
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(step, "step");
        if (firstAttempt < 1 || lastAttempt < firstAttempt) {
            throw new IllegalArgumentException(
                    "An episode's attempts run upwards from 1, not from " + firstAttempt + " to " + lastAttempt);
        }
        Objects.requireNonNull(outcome, "outcome");
        failureClass = cut(failureClass, FAILURE_CLASS_LIMIT);
        evidence = Objects.requireNonNull(evidence, "evidence").stream().sorted().distinct().toList();
        if (evidence.stream().anyMatch(sequence -> sequence < 1)) {
            throw new IllegalArgumentException("Evidence is board sequences, which start at 1");
        }
        summary = cut(summary, SUMMARY_LIMIT);
        if (summary == null) {
            throw new IllegalArgumentException("An episode needs a summary of what its step did");
        }
        lesson = cut(lesson, LESSON_LIMIT);
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
        Objects.requireNonNull(endedAt, "endedAt");
    }

    /** The SHA-256 of where it came from: its work, step, attempt range, agent and contract version. */
    public String id() {
        return TextDigest.sha256(String.join("|", this.work.value(), this.step.value(),
                this.firstAttempt + "-" + this.lastAttempt, this.agent.value(),
                Integer.toString(this.contractVersion)));
    }

    /** Stripped and cut to {@code limit} characters; {@code null} when blank. */
    private static String cut(String text, int limit) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String stripped = text.strip();
        return stripped.length() <= limit ? stripped : stripped.substring(0, limit - 1) + "…";
    }
}
