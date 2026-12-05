package com.davidparry.factory.adapter.improvement;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.ScreenDecision;

import static org.assertj.core.api.Assertions.assertThat;

/** A thread records only into a pass it opened, and only into a store it was given. */
class ReplayTest {

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    @AfterEach
    void reset() {
        Replay.close();
        Replay.use(ImprovementStore.none());
    }

    @Test
    void aThreadWithNoOpenPassRecordsNothing() {
        Replay.use(this.store);
        Replay.open(null);

        assertThat(Replay.nest("readiness")).isFalse();
        Replay.unnest(true);
        Replay.screen(new ScreenDecision(false, "allowed", null, "the requirements", null));
        Replay.metrics("status: completed");
        Replay.model("decision", "the requirements", "ready");

        assertThat(this.store.list()).isEmpty();
    }

    @Test
    void aNullStoreRecordsNothingAndANestWithoutAnAgentPushesNoFrame() {
        UUID pass = this.store.open(new WorkId("billing"), Instant.parse("2026-11-23T12:00:00Z"));
        Replay.use(null);
        Replay.open(pass);
        Replay.model("decision", "the requirements", "ready");
        assertThat(this.store.turns(pass)).isEmpty();

        Replay.use(this.store);
        assertThat(Replay.nest(null)).isFalse();
        Replay.model("decision", "the requirements", "ready");

        assertThat(this.store.turns(pass)).singleElement().satisfies(turn -> assertThat(turn.agent()).isNull());
    }
}
