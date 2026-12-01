package com.davidparry.factory.domain.improvement;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;

class ImprovementStoreTest {

    private static final Instant NOON = Instant.parse("2026-11-23T12:00:00Z");

    @Test
    void theStoreThatKeepsNothingRecordsNothingAndLeasesNothing() {
        ImprovementStore store = ImprovementStore.none();
        UUID pass = UUID.randomUUID();
        Judgment judgment = Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question");

        store.append(pass, new TurnDraft("readiness", 1, null, "qwen3:8b", TurnKind.MODEL, "reply"));
        store.finish(pass, RunStatus.COMPLETED, "metrics");
        store.saveJudgment(pass, judgment);
        store.replaceJudgment(pass, judgment);
        store.release(pass);
        store.markJudged(pass);
        store.discard(pass);

        assertThat(store.open(new WorkId("billing"), NOON)).isNull();
        assertThat(store.turns(pass)).isEmpty();
        assertThat(store.lease(NOON, Duration.ofMinutes(5))).isEmpty();
        assertThat(store.judgments(pass)).isEmpty();
        assertThat(store.deleteSuggestion(pass, "readiness")).isFalse();
        assertThat(store.recent(AgentId.READINESS, 5)).isEmpty();
        assertThat(store.list()).isEmpty();
        assertThat(store.get(pass)).isEmpty();
        assertThat(store.sweep(NOON)).isZero();
        assertThat(ImprovementStore.none()).isSameAs(store);
    }
}
