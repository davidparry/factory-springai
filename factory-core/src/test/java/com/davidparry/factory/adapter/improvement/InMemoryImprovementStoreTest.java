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

        this.store.saveJudgment(pass, Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question"));
        this.store.replaceJudgment(pass, Judgment.instruction("design.components", Verdict.MISSED, "another agent"));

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

    private UUID pending(String work, Instant opened) {
        UUID pass = this.store.open(new WorkId(work), opened);
        this.store.append(pass, new TurnDraft("readiness", 1, null, "model", TurnKind.MODEL, work));
        this.store.finish(pass, RunStatus.COMPLETED, "metrics");
        return pass;
    }
}
