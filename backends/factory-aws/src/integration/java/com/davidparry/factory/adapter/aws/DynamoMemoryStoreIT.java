package com.davidparry.factory.adapter.aws;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.MemoryStoreContract;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class DynamoMemoryStoreIT extends MemoryStoreContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new DynamoMemoryStore(this.opened.add(FlociAws.freshTables()), clock);
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }

    @Test
    void anAppendOverATransactionsWritesIsRefusedAndWritesNothing() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        List<NewEntry> entries = IntStream.range(0, 100).mapToObj(i -> decision("SECRET_PAYLOAD-" + i)).toList();

        assertThatIllegalArgumentException().isThrownBy(() -> store.append(WORK, 0, READINESS, entries))
                .withMessageContaining("work-1")
                .withMessageContaining("needs 101 writes")
                .withMessageNotContaining("SECRET_PAYLOAD");
        assertThat(store.history(WORK)).isEmpty();
        assertThat(store.head(WORK)).isZero();
    }

    @Test
    void anEntryOverAnItemsSizeIsRefusedWithoutItsPayloadInTheError() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        String payload = "SECRET_PAYLOAD" + "x".repeat(DynamoMemoryTables.MAX_ITEM_BYTES);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> store.append(WORK, 0, READINESS, List.of(decision(payload))))
                .withMessageContaining("work-1")
                .withMessageContaining("at most 400 KB")
                .withMessageNotContaining("SECRET_PAYLOAD");
        assertThat(store.head(WORK)).isZero();
    }

    @Test
    void anAppendOverATransactionsSizeIsRefused() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        String payload = "x".repeat(390 * 1024);
        List<NewEntry> entries = Collections.nCopies(11, decision(payload));

        assertThatIllegalArgumentException().isThrownBy(() -> store.append(WORK, 0, READINESS, entries))
                .withMessageContaining("at most 4 MB");
        assertThat(store.head(WORK)).isZero();
    }

    @Test
    void anEntryJustUnderTheLimitsIsStored() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        List<NewEntry> entries = IntStream.range(0, 99).mapToObj(i -> decision("entry-" + i)).toList();

        store.append(WORK, 0, READINESS, entries);
        store.append(WORK, 99, READINESS, List.of(decision("x".repeat(390 * 1024))));

        assertThat(store.history(WORK)).hasSize(100);
    }

    private static NewEntry decision(String payload) {
        return new NewEntry(MemoryId.DECISIONS, "Verdict", payload);
    }
}
