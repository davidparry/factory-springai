package com.davidparry.factory.contract;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What every {@link ImprovementStore} must do: keep a pass's turns in order, lease a pending pass
 * to one worker at a time, replace a judgment of the same agent, and drop passes by age.
 */
public abstract class ImprovementStoreContract {

    protected static final Instant NOON = Instant.parse("2026-11-23T12:00:00Z");

    /** A store on the shared backend. Each call may stand for another process. */
    protected abstract ImprovementStore newStore();

    /** Another handle on the same rows {@link #newStore()} just opened. Must not clear them. */
    protected abstract ImprovementStore anotherStore();

    @Test
    void turnsAreAppendedInOrder() {
        ImprovementStore store = newStore();
        var pass = store.open(new WorkId("billing"), NOON);

        store.append(pass, turn("readiness", "first"));
        store.append(pass, turn("readiness", "second"));

        assertThat(store.turns(pass)).extracting(row -> row.sequence() + ":" + row.payload())
                .containsExactly("1:first", "2:second");
    }

    @Test
    void aSecondWorkerDoesNotTakeALeasedPass() {
        ImprovementStore first = newStore();
        var pass = pending(first, "billing");

        assertThat(first.lease(NOON, Duration.ofMinutes(5))).isPresent();
        assertThat(anotherStore().lease(NOON, Duration.ofMinutes(5))).isEmpty();
        assertThat(first.get(pass)).hasValueSatisfying(view -> assertThat(view.state()).isEqualTo("PENDING"));
    }

    @Test
    void aLeaseCanBeTakenAgainAfterItEndsOrIsReleased() {
        ImprovementStore first = newStore();
        pending(first, "billing");
        first.lease(NOON, Duration.ofMinutes(5));

        first.release(first.list().getFirst().id());

        assertThat(anotherStore().lease(NOON, Duration.ofMinutes(5))).isPresent();
    }

    @Test
    void anExpiredLeaseCanBeTaken() {
        ImprovementStore store = newStore();
        pending(store, "billing");
        store.lease(NOON, Duration.ofMinutes(5));

        assertThat(store.lease(NOON.plus(Duration.ofMinutes(5)).plusSeconds(1), Duration.ofMinutes(5))).isPresent();
    }

    @Test
    void aJudgmentOfTheSameAgentReplacesTheEarlierOne() {
        ImprovementStore store = newStore();
        var pass = pending(store, "billing");
        store.saveJudgment(pass, Judgment.instruction("readiness", Verdict.MISSED, "first"));
        store.saveJudgment(pass, Judgment.instruction("readiness", Verdict.PARTIAL, "second"));

        assertThat(store.judgments(pass)).singleElement()
                .satisfies(judgment -> assertThat(judgment.suggestion()).isEqualTo("second"));
        assertThat(store.turns(pass).stream().filter(turn -> turn.kind() == TurnKind.JUDGMENT)).hasSize(2);
    }

    @Test
    void replacingAJudgmentStoresTheBranchAndDiffWithoutAnotherTurn() {
        ImprovementStore store = newStore();
        var pass = pending(store, "billing");
        Judgment saved = new Judgment("design.components", Verdict.MISSED, ChangeKind.PACK, "name real ids",
                List.of(new FileEdit("agents/design-components/system.md", "only real ids")), null);
        store.saveJudgment(pass, saved);

        store.replaceJudgment(pass, saved.withPublish(null, "git publishing is off")
                .withLocal("improve/billing/design-components", "--- a/pack\n+only real ids"));

        assertThat(store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.publishNote()).isEqualTo("git publishing is off");
            assertThat(judgment.branch()).isEqualTo("improve/billing/design-components");
            assertThat(judgment.diff()).contains("only real ids");
            assertThat(judgment.edits()).singleElement()
                    .satisfies(edit -> assertThat(edit.content()).isEqualTo("only real ids"));
        });
        assertThat(store.turns(pass).stream().filter(turn -> turn.kind() == TurnKind.JUDGMENT)).hasSize(1);
    }

    @Test
    void recentJudgmentsAreNewestFirst() {
        ImprovementStore store = newStore();
        var older = pending(store, "billing");
        store.saveJudgment(older, Judgment.instruction("readiness", Verdict.MISSED, "older"));
        var newer = store.open(new WorkId("billing-2"), NOON.plusSeconds(1));
        store.append(newer, turn("readiness", "billing-2"));
        store.finish(newer, RunStatus.COMPLETED, "metrics");
        store.saveJudgment(newer, Judgment.instruction("readiness", Verdict.MET, "newer"));

        assertThat(store.recent(AgentId.READINESS, 1)).extracting(Judgment::suggestion).containsExactly("newer");
        assertThat(store.recent(AgentId.READINESS, 2)).extracting(Judgment::suggestion)
                .containsExactly("newer", "older");
    }

    @Test
    void aSweepDropsPassesOpenedBeforeTheCutoff() {
        ImprovementStore store = newStore();
        var old = store.open(new WorkId("old"), NOON.minus(Duration.ofDays(91)));
        store.append(old, turn("readiness", "kept until the sweep"));
        store.finish(old, RunStatus.COMPLETED, "metrics");
        var fresh = pending(store, "fresh");

        assertThat(store.sweep(NOON.minus(Duration.ofDays(90)))).isEqualTo(1);
        assertThat(store.get(old)).isEmpty();
        assertThat(store.get(fresh)).isPresent();
    }

    @Test
    void deletingASuggestionDropsItsJudgmentAndTheLastOneDropsTheReplay() {
        ImprovementStore store = newStore();
        var pass = pending(store, "billing");
        store.saveJudgment(pass, Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question"));
        store.saveJudgment(pass, Judgment.instruction("design.components", Verdict.MISSED, "narrow the pack"));
        store.markJudged(pass);
        var open = store.open(new WorkId("open"), NOON);
        store.append(open, turn("readiness", "still working"));
        store.saveJudgment(open, Judgment.instruction("readiness", Verdict.PARTIAL, "not finished"));

        assertThat(store.deleteSuggestion(pass, "readiness")).isTrue();
        assertThat(store.judgments(pass)).extracting(Judgment::agent).containsExactly("design.components");
        assertThat(store.turns(pass)).extracting(ReplayTurn::payload).contains("billing").doesNotContain("ask one question");
        assertThat(store.deleteSuggestion(pass, "design.components")).isTrue();
        assertThat(store.judgments(pass)).isEmpty();
        assertThat(store.turns(pass)).isEmpty();
        assertThat(store.get(pass)).isPresent();
        assertThat(store.deleteSuggestion(open, "readiness")).isFalse();
        assertThat(store.turns(open)).extracting(ReplayTurn::payload).contains("still working", "not finished");
    }

    @Test
    void onlyAnOpenPassIsFinishedAndOnlyAKnownPassIsJudged() {
        ImprovementStore store = newStore();
        var pass = pending(store, "billing");

        assertThatThrownBy(() -> store.finish(pass, RunStatus.FAILED, "again"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> store.markJudged(java.util.UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(store.get(pass)).hasValueSatisfying(view -> assertThat(view.status()).isEqualTo(RunStatus.COMPLETED));
    }

    @Test
    void aTurnOrAJudgmentForAPassNeverOpenedIsRefused() {
        ImprovementStore store = newStore();
        var unknown = java.util.UUID.randomUUID();

        assertThatThrownBy(() -> store.append(unknown, turn("readiness", "billing")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("No improvement pass " + unknown);
        assertThatThrownBy(() -> store.saveJudgment(unknown, Judgment.instruction("readiness", Verdict.PARTIAL, "ask")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("No improvement pass " + unknown);
        assertThat(store.turns(unknown)).isEmpty();
        assertThat(store.judgments(unknown)).isEmpty();
    }

    @Test
    void anOpenPassHasNoStatusUntilItFinishes() {
        ImprovementStore store = newStore();
        var open = store.open(new WorkId("billing"), NOON);

        assertThat(store.get(open)).hasValueSatisfying(view -> {
            assertThat(view.status()).isNull();
            assertThat(view.state()).isEqualTo("OPEN");
        });
        assertThat(store.list()).singleElement().satisfies(view -> assertThat(view.status()).isNull());
    }

    @Test
    void aSuggestionIsDeletedByItsAgentAndRecentJudgmentsNeedALimit() {
        ImprovementStore store = newStore();
        var pass = pending(store, "billing");
        store.saveJudgment(pass, Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question"));
        store.markJudged(pass);

        assertThatThrownBy(() -> store.deleteSuggestion(pass, " ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> store.deleteSuggestion(pass, null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(store.deleteSuggestion(pass, "design.components")).isFalse();
        assertThat(store.deleteSuggestion(java.util.UUID.randomUUID(), "readiness")).isFalse();
        assertThatThrownBy(() -> store.recent(AgentId.READINESS, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(store.judgments(pass)).extracting(Judgment::agent).containsExactly("readiness");
    }

    @Test
    void aDiscardedPassIsGoneAndAJudgedPassStays() {
        ImprovementStore store = newStore();
        var open = store.open(new WorkId("open"), NOON);
        var judged = pending(store, "judged");
        store.markJudged(judged);

        store.discard(open);
        store.discard(judged);

        assertThat(store.get(open)).isEmpty();
        assertThat(store.get(judged)).isPresent();
    }

    private static java.util.UUID pending(ImprovementStore store, String work) {
        var pass = store.open(new WorkId(work), NOON);
        store.append(pass, turn("readiness", work));
        store.finish(pass, RunStatus.COMPLETED, "metrics");
        return pass;
    }

    private static TurnDraft turn(String agent, String payload) {
        return new TurnDraft(agent, 1, null, "model", TurnKind.MODEL, payload);
    }
}
