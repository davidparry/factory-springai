package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeenDeliveriesTest {

    private static final WorkId TARGET = new WorkId("alert-abc123-20261204T100000Z");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    @Test
    void aDeliveryIsClaimedOnceAndItsMarkerNamesItsWork() {
        SeenDeliveries seen = new SeenDeliveries(this.memory);

        assertThat(seen.claim("alert\nabc123", TARGET)).isTrue();
        assertThat(seen.claim("alert\nabc123", TARGET)).isFalse();
        assertThat(seen.claim("alert\ndef456", TARGET)).as("another delivery has its own marker").isTrue();

        MemoryEntry marker = this.memory.visible(SeenDeliveries.work("alert\nabc123"), SeenDeliveries.SEEN).getFirst();
        assertThat(marker.payload()).isEqualTo(TARGET.value());
        assertThat(marker.producer()).isEqualTo(Producer.source("intake"));
        assertThat(marker.sequence()).as("written at the empty head").isEqualTo(1);
    }

    @Test
    void aReleasedDeliveryIsTakenAgain() {
        SeenDeliveries seen = new SeenDeliveries(this.memory);
        seen.release("never-claimed");
        assertThat(this.memory.head(SeenDeliveries.work("never-claimed"))).isZero();

        seen.claim("event\n/tickets\n7", TARGET);
        seen.release("event\n/tickets\n7");

        assertThat(seen.claim("event\n/tickets\n7", TARGET)).isTrue();
        assertThat(this.memory.history(SeenDeliveries.work("event\n/tickets\n7"))).extracting(MemoryEntry::hidden)
                .containsExactly(true, false);
    }

    @Test
    void ofTwoCopiesThatArriveTogetherOnlyOneIsClaimed() {
        InMemoryMemoryStore racing = new InMemoryMemoryStore(Clock.systemUTC()) {
            private boolean raced;

            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer,
                    List<NewEntry> entries) {
                if (!this.raced) {
                    this.raced = true;
                    super.append(work, expectedHead, producer, entries);
                }
                return super.append(work, expectedHead, producer, entries);
            }
        };

        assertThat(new SeenDeliveries(racing).claim("alert\nabc123", TARGET)).isFalse();
        assertThat(racing.visible(SeenDeliveries.work("alert\nabc123"), SeenDeliveries.SEEN)).hasSize(1);
    }

    @Test
    void aReleaseThatMeetsAMovedIndexHidesTheMarkerOnItsNextTry() {
        InMemoryMemoryStore moving = new InMemoryMemoryStore(Clock.systemUTC()) {
            private boolean moved;

            @Override
            public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
                if (!this.moved) {
                    this.moved = true;
                    throw new MemoryConflictException(work, expectedHead, expectedHead + 1);
                }
                return super.hide(work, expectedHead, sequence);
            }
        };
        SeenDeliveries seen = new SeenDeliveries(moving);
        seen.claim("alert\nabc123", TARGET);

        seen.release("alert\nabc123");

        assertThat(moving.visible(SeenDeliveries.work("alert\nabc123"), SeenDeliveries.SEEN)).isEmpty();
    }

    @Test
    void aClaimOnAnIndexThatKeepsMovingIsGivenUpOn() {
        AtomicInteger appends = new AtomicInteger();
        InMemoryMemoryStore busy = new InMemoryMemoryStore(Clock.systemUTC()) {
            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer,
                    List<NewEntry> entries) {
                appends.incrementAndGet();
                throw new MemoryConflictException(work, expectedHead, expectedHead + 1);
            }
        };

        assertThatThrownBy(() -> new SeenDeliveries(busy).claim("alert\nabc123", TARGET))
                .isInstanceOf(MemoryConflictException.class);
        assertThat(appends).hasValue(RunBoard.APPEND_TRIES);
    }

    @Test
    void aReleaseOnAnIndexThatKeepsMovingIsGivenUpOn() {
        AtomicInteger hides = new AtomicInteger();
        InMemoryMemoryStore busy = new InMemoryMemoryStore(Clock.systemUTC()) {
            @Override
            public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
                hides.incrementAndGet();
                throw new MemoryConflictException(work, expectedHead, expectedHead + 1);
            }
        };
        SeenDeliveries seen = new SeenDeliveries(busy);
        seen.claim("alert\nabc123", TARGET);

        assertThatThrownBy(() -> seen.release("alert\nabc123")).isInstanceOf(MemoryConflictException.class);
        assertThat(hides).hasValue(RunBoard.APPEND_TRIES);
    }

    @Test
    void eachKeyHasAReservedIndexWorkNamedByItsSha256() {
        assertThat(SeenDeliveries.work("abc").value())
                .isEqualTo("intake-seen-ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(SeenDeliveries.reserved(SeenDeliveries.work("abc"))).isTrue();
        assertThat(SeenDeliveries.reserved(TARGET)).isFalse();
        assertThat(SeenDeliveries.work("abd")).isNotEqualTo(SeenDeliveries.work("abc"));
    }

    @Test
    void aDigestThisJvmLacksIsAnIllegalState() {
        assertThatThrownBy(() -> SeenDeliveries.digest("no-such-digest", "abc"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("This JVM has no no-such-digest");
    }
}
