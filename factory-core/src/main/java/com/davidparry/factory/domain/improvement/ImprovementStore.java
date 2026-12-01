package com.davidparry.factory.domain.improvement;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * The replay of every pass and the judgments of the agents that took part. A pass is opened when
 * a factory pass starts, turns are appended as they happen, and {@link #finish} leaves it pending
 * for a worker that does not run on the factory's thread. The row is the queue: a lost wake-up
 * still leaves a pending pass to be leased.
 */
public interface ImprovementStore {

    /** A store that keeps nothing. Recording against it is a no-op. */
    static ImprovementStore none() {
        return NoOp.INSTANCE;
    }

    /** Opens a pass for {@code work} at {@code now} and returns its id. */
    UUID open(WorkId work, Instant now);

    /** Appends {@code turn} to {@code passId}, numbering it after the turns already stored. */
    void append(UUID passId, TurnDraft turn);

    /** The turns of {@code passId}, in the order they were appended. */
    List<ReplayTurn> turns(UUID passId);

    /**
     * Marks {@code passId} pending with the factory {@code status} it stopped in and the metrics
     * snapshot. A pass that was not open is refused.
     */
    void finish(UUID passId, RunStatus status, String metrics);

    /** Drops {@code passId}. An already-judged pass is left as it is. */
    void discard(UUID passId);

    /**
     * The oldest pending pass whose lease is free or ended before {@code now}, leased until
     * {@code now} plus {@code hold}. Empty when none is waiting.
     */
    Optional<LeasedPass> lease(Instant now, Duration hold);

    /** Puts a leased pass back to pending so another worker can take it. */
    void release(UUID passId);

    /**
     * Stores {@code judgment} for {@code passId}, replacing an earlier judgment of the same agent,
     * and appends it to the replay.
     */
    void saveJudgment(UUID passId, Judgment judgment);

    /**
     * Replaces the judgment {@code judgment} already stored for its agent. No replay turn is
     * appended. A pass with no such judgment is left as it is.
     */
    void replaceJudgment(UUID passId, Judgment judgment);

    /** The judgments stored for {@code passId}, in the order they were saved. */
    List<Judgment> judgments(UUID passId);

    /**
     * Removes the suggestion {@code agent} made on {@code passId}, and the learning replay when
     * that was the last suggestion. An open pass is left as it is, because that conversation is
     * still the ongoing work. Returns whether a suggestion was removed.
     */
    boolean deleteSuggestion(UUID passId, String agent);

    /** The newest judgments of {@code agent}, up to {@code limit}, newest first. */
    List<Judgment> recent(AgentId agent, int limit);

    /** Marks {@code passId} judged so it is not leased again. */
    void markJudged(UUID passId);

    /** Every pass, oldest first. */
    List<PassView> list();

    /** The pass, or empty when {@code passId} is unknown. */
    Optional<PassView> get(UUID passId);

    /** Deletes passes opened before {@code olderThan}, and their turns and judgments. */
    int sweep(Instant olderThan);

    /** Keeps nothing and leases nothing. */
    final class NoOp implements ImprovementStore {

        static final NoOp INSTANCE = new NoOp();

        private NoOp() {
        }

        @Override
        public UUID open(WorkId work, Instant now) {
            return null;
        }

        @Override
        public void append(UUID passId, TurnDraft turn) {
        }

        @Override
        public List<ReplayTurn> turns(UUID passId) {
            return List.of();
        }

        @Override
        public void finish(UUID passId, RunStatus status, String metrics) {
        }

        @Override
        public void discard(UUID passId) {
        }

        @Override
        public Optional<LeasedPass> lease(Instant now, Duration hold) {
            return Optional.empty();
        }

        @Override
        public void release(UUID passId) {
        }

        @Override
        public void saveJudgment(UUID passId, Judgment judgment) {
        }

        @Override
        public void replaceJudgment(UUID passId, Judgment judgment) {
        }

        @Override
        public List<Judgment> judgments(UUID passId) {
            return List.of();
        }

        @Override
        public boolean deleteSuggestion(UUID passId, String agent) {
            return false;
        }

        @Override
        public List<Judgment> recent(AgentId agent, int limit) {
            return List.of();
        }

        @Override
        public void markJudged(UUID passId) {
        }

        @Override
        public List<PassView> list() {
            return List.of();
        }

        @Override
        public Optional<PassView> get(UUID passId) {
            return Optional.empty();
        }

        @Override
        public int sweep(Instant olderThan) {
            return 0;
        }
    }
}
