package com.davidparry.factory.adapter.azure;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.MemoryStoreContract;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CosmosMemoryStoreIT extends MemoryStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new CosmosMemoryStore(FlociAzure.freshContainers(), clock);
    }

    @Test
    void anAppendOverABatchsOperationsIsRefusedAndWritesNothing() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        List<NewEntry> entries = IntStream.range(0, 100).mapToObj(i -> decision("SECRET_PAYLOAD-" + i)).toList();

        assertThatIllegalArgumentException().isThrownBy(() -> store.append(WORK, 0, READINESS, entries))
                .withMessageContaining("work-1")
                .withMessageContaining("needs 101 operations")
                .withMessageNotContaining("SECRET_PAYLOAD");
        assertThat(store.history(WORK)).isEmpty();
        assertThat(store.head(WORK)).isZero();
    }

    @Test
    void anEntryOverADocumentsSizeIsRefusedWithoutItsPayloadInTheError() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        String payload = "SECRET_PAYLOAD" + "x".repeat(CosmosMemoryContainers.MAX_DOCUMENT_BYTES);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> store.append(WORK, 0, READINESS, List.of(decision(payload))))
                .withMessageContaining("work-1")
                .withMessageContaining("a Cosmos DB document holds at most 2 MB")
                .withMessageNotContaining("SECRET_PAYLOAD");
        assertThat(store.head(WORK)).isZero();
    }

    @Test
    void anAppendOverABatchsSizeIsRefused() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        List<NewEntry> entries = Collections.nCopies(3, decision("x".repeat(700 * 1024)));

        assertThatIllegalArgumentException().isThrownBy(() -> store.append(WORK, 0, READINESS, entries))
                .withMessageContaining("a Cosmos DB batch takes at most 2 MB");
        assertThat(store.head(WORK)).isZero();
    }

    @Test
    void appendsJustUnderTheLimitsAreStored() {
        MemoryStore store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        List<NewEntry> entries = IntStream.range(0, 99).mapToObj(i -> decision("entry-" + i)).toList();

        store.append(WORK, 0, READINESS, entries);
        store.append(WORK, 99, READINESS, List.of(decision("x".repeat(1900 * 1024))));

        assertThat(store.history(WORK)).hasSize(100);
        assertThat(store.head(WORK)).isEqualTo(100);
    }

    @Test
    void aBoardWhoseDatabaseIsGoneFailsNamingTheWorkAndNotThePayload() {
        MemoryStore store = new CosmosMemoryStore(FlociAzure.missingContainers(), Clock.fixed(NOW, ZoneOffset.UTC));

        assertThatIllegalStateException()
                .isThrownBy(() -> store.append(WORK, 0, READINESS, List.of(decision("SECRET_PAYLOAD"))))
                .withMessageContaining("work-1")
                .withMessageNotContaining("SECRET_PAYLOAD");
        assertThatIllegalStateException().isThrownBy(() -> store.hide(WORK, 0, 1)).withMessageContaining("work-1");
        assertThatIllegalStateException().isThrownBy(() -> store.history(WORK)).withMessageContaining("work-1");
        assertThatIllegalStateException().isThrownBy(() -> store.head(WORK)).withMessageContaining("work-1");
    }

    private static NewEntry decision(String payload) {
        return new NewEntry(MemoryId.DECISIONS, "Verdict", payload);
    }
}
