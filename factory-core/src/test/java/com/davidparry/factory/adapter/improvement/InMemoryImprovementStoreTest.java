package com.davidparry.factory.adapter.improvement;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;

/** What the improvement contract leaves open: unknown passes, several pending passes, and other agents. */
class InMemoryImprovementStoreTest {

    private static final Instant NOON = Instant.parse("2026-11-23T12:00:00Z");

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    @Test
    void anUnknownPassHasNoTurnsAndNothingHappensToIt() {
        UUID unknown = UUID.randomUUID();

        this.store.discard(unknown);
        this.store.release(unknown);
        this.store.replaceJudgment(unknown, Judgment.instruction("readiness", Verdict.MET, "nothing to replace"));

        assertThat(this.store.turns(unknown)).isEmpty();
        assertThat(this.store.judgments(unknown)).isEmpty();
        assertThat(this.store.get(unknown)).isEmpty();
        assertThat(this.store.deleteSuggestion(unknown, "readiness")).isFalse();
        assertThat(this.store.list()).isEmpty();
    }

    @Test
    void theOldestPendingPassIsLeasedFirstAndAJudgedPassIsNotReleasedBack() {
        UUID newer = pending("newer", NOON.plusSeconds(60));
        UUID older = pending("older", NOON);

        assertThat(this.store.lease(NOON, Duration.ofMinutes(5))).get().extracting(LeasedPass::id).isEqualTo(older);
        this.store.markJudged(older);
        this.store.release(older);

        assertThat(this.store.lease(NOON, Duration.ofMinutes(5))).get().extracting(LeasedPass::id).isEqualTo(newer);
        assertThat(this.store.lease(NOON, Duration.ofMinutes(5))).isEmpty();
        assertThat(this.store.get(older)).hasValueSatisfying(view -> assertThat(view.state()).isEqualTo("JUDGED"));
    }

    @Test
    void aJudgmentIsReplacedOnlyWhereItsAgentJudged() {
        UUID pass = pending("billing", NOON);

        this.store.replaceJudgment(pass, Judgment.instruction("readiness", Verdict.MET, "nothing judged yet"));
        assertThat(this.store.judgments(pass)).isEmpty();
        assertThat(this.store.deleteSuggestion(pass, "readiness")).as("nothing to delete").isFalse();
        UUID open = this.store.open(new WorkId("still-open"), NOON);
        assertThat(this.store.deleteSuggestion(open, "readiness")).isFalse();

        this.store.saveJudgment(pass, Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question"));
        this.store.replaceJudgment(pass, Judgment.instruction("design.components", Verdict.MISSED, "another agent"));
        assertThat(this.store.deleteSuggestion(pass, "design.components")).isFalse();

        assertThat(this.store.judgments(pass)).extracting(Judgment::suggestion).containsExactly("ask one question");
    }

    @Test
    void recentJudgmentsAreTheAgentsOwn() {
        UUID pass = pending("billing", NOON);
        this.store.saveJudgment(pass, Judgment.instruction("readiness", Verdict.PARTIAL, "readiness"));
        this.store.saveJudgment(pass, Judgment.instruction("design.components", Verdict.MISSED, "design"));

        assertThat(this.store.recent(AgentId.READINESS, 5)).extracting(Judgment::suggestion)
                .containsExactly("readiness");
    }

    @Test
    void sharedStateUnknownPassesAndHousekeepingFollowTheStoreRules() {
        InMemoryImprovementStore.State state = this.store.state();
        InMemoryImprovementStore shared = new InMemoryImprovementStore(state);
        UUID open = shared.open(new WorkId("open"), NOON);
        shared.append(open, new TurnDraft("readiness", 1, null, "model", TurnKind.MODEL, "open"));
        shared.finish(open, RunStatus.COMPLETED, "metrics");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> shared.finish(open, RunStatus.FAILED, "m"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not open");
        shared.saveJudgment(open, Judgment.instruction("readiness", Verdict.PARTIAL, "one"));
        shared.saveJudgment(open, Judgment.instruction("design.components", Verdict.MISSED, "two"));
        assertThat(shared.deleteSuggestion(open, "readiness")).isTrue();
        assertThat(shared.judgments(open)).extracting(Judgment::agent).containsExactly("design.components");
        assertThat(shared.deleteSuggestion(open, "design.components")).isTrue();
        assertThat(shared.judgments(open)).isEmpty();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> shared.deleteSuggestion(open, " "))
                .isInstanceOf(IllegalArgumentException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> shared.deleteSuggestion(open, null))
                .isInstanceOf(IllegalArgumentException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> shared.recent(AgentId.READINESS, 0))
                .isInstanceOf(IllegalArgumentException.class);
        UUID judged = pending("judged", NOON.plusSeconds(1));
        this.store.saveJudgment(judged, Judgment.instruction("readiness", Verdict.MET, "keep"));
        this.store.markJudged(judged);
        this.store.discard(judged);
        assertThat(this.store.get(judged)).isPresent();
        InMemoryImprovementStore leases = new InMemoryImprovementStore();
        UUID leased = leases.open(new WorkId("leased"), NOON.plusSeconds(2));
        leases.finish(leased, RunStatus.COMPLETED, "metrics");
        assertThat(leases.lease(NOON.plusSeconds(2), java.time.Duration.ofMinutes(5))).isPresent();
        assertThat(leases.lease(NOON.plusSeconds(2), java.time.Duration.ofMinutes(5))).isEmpty();
        leases.release(leased);
        assertThat(leases.lease(NOON.plusSeconds(3), java.time.Duration.ofMinutes(1))).isPresent();
        assertThat(leases.lease(NOON.plusSeconds(3).plus(java.time.Duration.ofMinutes(2)),
                java.time.Duration.ofMinutes(1))).isPresent();
        UUID older = pending("older-recent", NOON.minusSeconds(10));
        this.store.saveJudgment(older, Judgment.instruction("readiness", Verdict.PARTIAL, "old"));
        UUID newer = pending("newer-recent", NOON.plusSeconds(20));
        this.store.saveJudgment(newer, Judgment.instruction("readiness", Verdict.PARTIAL, "new"));
        assertThat(this.store.recent(AgentId.READINESS, 1)).extracting(Judgment::suggestion).containsExactly("new");
        assertThat(this.store.sweep(NOON.minusSeconds(100))).isZero();
        assertThat(this.store.sweep(NOON.plusSeconds(100))).isPositive();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> this.store.append(java.util.UUID.randomUUID(),
                new TurnDraft("readiness", 1, null, "model", TurnKind.MODEL, "x")))
                .isInstanceOf(IllegalArgumentException.class);
        this.store.discard(open);
        this.store.release(open);
    }

    private UUID pending(String work, Instant opened) {
        UUID pass = this.store.open(new WorkId(work), opened);
        this.store.append(pass, new TurnDraft("readiness", 1, null, "model", TurnKind.MODEL, work));
        this.store.finish(pass, RunStatus.COMPLETED, "metrics");
        return pass;
    }
}
