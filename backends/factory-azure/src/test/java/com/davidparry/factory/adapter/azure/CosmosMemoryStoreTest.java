package com.davidparry.factory.adapter.azure;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.azure.cosmos.models.CosmosBatch;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;
import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static com.davidparry.factory.adapter.azure.CosmosMocks.batch;
import static com.davidparry.factory.adapter.azure.CosmosMocks.reads;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class CosmosMemoryStoreTest {

    private static final WorkId WORK = new WorkId("work-1");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final CosmosMocks cosmos = new CosmosMocks();

    private final CosmosMemoryStore store = new CosmosMemoryStore(this.cosmos.containers,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void anAppendRefusedForAnyReasonButARaceFailsAtOnce() {
        reads(this.cosmos.board, "head", (Stored) null);
        given(this.cosmos.board.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(429, 429, 424));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.store.append(WORK, 0, Producer.human(),
                        List.of(new NewEntry(MemoryId.DECISIONS, "String", "SECRET_PAYLOAD"))))
                .withMessage("An append to work 'work-1' was refused by Cosmos DB with status 429");
        verify(this.cosmos.board, times(1)).executeCosmosBatch(any(CosmosBatch.class));
    }

    @Test
    void anAppendThatKeepsRacingGivesUpAfterTenAttempts() {
        reads(this.cosmos.board, "head", (Stored) null);
        given(this.cosmos.board.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(409, 409, 424));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.store.append(WORK, 0, Producer.human(),
                        List.of(new NewEntry(MemoryId.DECISIONS, "String", "SECRET_PAYLOAD"))))
                .withMessage("An append to work 'work-1' was refused by Cosmos DB with status 409");
        verify(this.cosmos.board, times(10)).executeCosmosBatch(any(CosmosBatch.class));
    }

    @Test
    void aHideThatKeepsRacingGivesUpAfterTenAttempts() {
        reads(this.cosmos.board, "head", head(1));
        reads(this.cosmos.board, "entry-0000000000000000001", entry(1));
        given(this.cosmos.board.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(412, 412, 424));

        assertThatIllegalStateException().isThrownBy(() -> this.store.hide(WORK, 1, 1))
                .withMessage("A hide on work 'work-1' was refused by Cosmos DB with status 412");
        verify(this.cosmos.board, times(10)).executeCosmosBatch(any(CosmosBatch.class));
    }

    @Test
    void aHideThatRacedAnotherWriterReadsAgainAndLands() {
        reads(this.cosmos.board, "head", head(1));
        reads(this.cosmos.board, "entry-0000000000000000001", entry(1));
        given(this.cosmos.board.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(412, 412, 424),
                batch(200, 200, 200));

        MemoryEntry hidden = this.store.hide(WORK, 1, 1);

        assertThat(hidden.hidden()).isTrue();
        verify(this.cosmos.board, times(2)).executeCosmosBatch(any(CosmosBatch.class));
    }

    @Test
    void aHideRefusedForAnyReasonButARaceFailsAtOnce() {
        reads(this.cosmos.board, "head", head(1));
        reads(this.cosmos.board, "entry-0000000000000000001", entry(1));
        given(this.cosmos.board.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(403, 403, 424));

        assertThatIllegalStateException().isThrownBy(() -> this.store.hide(WORK, 1, 1))
                .withMessage("A hide on work 'work-1' was refused by Cosmos DB with status 403");
    }

    private static Stored head(long head) {
        return CosmosMocks.stored(Map.of("id", "head", "work", WORK.value(), "kind", "head", "head", head), "head-etag");
    }

    private static Stored entry(long sequence) {
        Map<String, Object> document = MemoryDocuments.entry(new MemoryEntry(WORK, sequence, MemoryId.DECISIONS,
                "String", "SECRET_PAYLOAD", Producer.human(), NOW, false));
        document.put("id", "entry-%019d".formatted(sequence));
        document.put("kind", "entry");
        return CosmosMocks.stored(document, "entry-etag");
    }
}
