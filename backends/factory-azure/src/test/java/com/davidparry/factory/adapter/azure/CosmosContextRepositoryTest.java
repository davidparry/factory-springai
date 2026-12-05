package com.davidparry.factory.adapter.azure;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;
import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;

import static com.davidparry.factory.adapter.azure.CosmosMocks.batch;
import static com.davidparry.factory.adapter.azure.CosmosMocks.error;
import static com.davidparry.factory.adapter.azure.CosmosMocks.finds;
import static com.davidparry.factory.adapter.azure.CosmosMocks.reads;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class CosmosContextRepositoryTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final ContextEntry CURRENCY = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR",
            "human:human", 1L);

    private static final ContextEntry REGION = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: region? A: EU",
            "human:human", 2L);

    private final CosmosMocks cosmos = new CosmosMocks();

    private final CosmosContextRepository repository = new CosmosContextRepository(this.cosmos.containers);

    @Test
    void savingAContextNobodyCreatedCreatesItsPointer() {
        reads(this.cosmos.contexts, "meta", (Stored) null);

        assertThat(this.repository.save(new MemoryContext(BILLING)).id()).isEqualTo(BILLING);

        verify(this.cosmos.contexts).createItem(argThat((Map<String, Object> meta) -> "meta".equals(meta.get("kind"))
                && Long.valueOf(0).equals(meta.get("next"))), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class));
    }

    @Test
    void aSaveWhosePointerRacedAnotherWriterPointsAgain() {
        reads(this.cosmos.contexts, "meta", meta("gen-old", 0));
        given(this.cosmos.contexts.replaceItem(anyMap(), eq("meta"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(error(412)).willReturn(null);
        finds(this.cosmos.contexts, "SELECT VALUE c.id", String.class, List.of());

        this.repository.save(new MemoryContext(BILLING));

        verify(this.cosmos.contexts, times(2)).replaceItem(anyMap(), eq("meta"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class));
    }

    @Test
    void aSaveRacedByAWriterThatCreatedThePointerFirstReplacesIt() {
        reads(this.cosmos.contexts, "meta", null, meta("gen-old", 0));
        given(this.cosmos.contexts.createItem(anyMap(), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(error(409));
        finds(this.cosmos.contexts, "SELECT VALUE c.id", String.class, List.of());

        this.repository.save(new MemoryContext(BILLING));

        verify(this.cosmos.contexts).replaceItem(anyMap(), eq("meta"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class));
    }

    @Test
    void aSaveThatKeepsRacingGivesUpAfterFiftyAttempts() {
        CosmosException raced = error(412);
        reads(this.cosmos.contexts, "meta", meta("gen-old", 0));
        given(this.cosmos.contexts.replaceItem(anyMap(), eq("meta"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(raced);

        assertThatIllegalStateException().isThrownBy(() -> this.repository.save(new MemoryContext(BILLING)))
                .withMessage("Memory context 'product:billing' could not be written")
                .withCause(raced);
        verify(this.cosmos.contexts, times(50)).replaceItem(anyMap(), eq("meta"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class));
    }

    @Test
    void aPointerWriteFailingForAnyOtherReasonSaysWhichContext() {
        CosmosException unavailable = error(503);
        reads(this.cosmos.contexts, "meta", meta("gen-old", 0));
        given(this.cosmos.contexts.replaceItem(anyMap(), eq("meta"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(unavailable);

        assertThatIllegalStateException().isThrownBy(() -> this.repository.save(new MemoryContext(BILLING)))
                .withMessage("Memory context 'product:billing' could not be written")
                .withCause(unavailable);
    }

    @Test
    void anAdditionRefusedForAnyReasonButARaceFailsAtOnce() {
        reads(this.cosmos.contexts, "meta", (Stored) null);
        given(this.cosmos.contexts.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(429, 429, 424));

        assertThatIllegalStateException().isThrownBy(() -> this.repository.addEntries(BILLING, List.of(CURRENCY)))
                .withMessage("An addition to memory context 'product:billing' was refused by Cosmos DB with status 429");
    }

    @Test
    void anAdditionThatKeepsRacingGivesUpAfterFiftyAttempts() {
        reads(this.cosmos.contexts, "meta", (Stored) null);
        given(this.cosmos.contexts.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(409, 409, 424));

        assertThatIllegalStateException().isThrownBy(() -> this.repository.addEntries(BILLING, List.of(CURRENCY)))
                .withMessage("An addition to memory context 'product:billing' was refused by Cosmos DB with status 409");
        verify(this.cosmos.contexts, times(50)).executeCosmosBatch(any(CosmosBatch.class));
    }

    @Test
    void aReadWhoseGenerationNeverHoldsStillIsReadAsTheLastTryFoundIt() {
        reads(this.cosmos.contexts, "meta",
                IntStream.range(0, 100).mapToObj(read -> meta("gen-" + read, 1)).toArray(Stored[]::new));
        finds(this.cosmos.contexts, "c.kind != 'meta'", CosmosMemoryContainers.DOCUMENT,
                List.of(entry("gen-98", 0, CURRENCY)));

        assertThat(this.repository.findById(BILLING)).hasValueSatisfying(
                context -> assertThat(context.entries()).containsExactly(CURRENCY));
        verify(this.cosmos.contexts, times(100)).readItem(eq("meta"), any(PartitionKey.class),
                eq(CosmosMemoryContainers.DOCUMENT));
    }

    @Test
    void aContextDeletedWhileItWasReadIsNotFound() {
        reads(this.cosmos.contexts, "meta", meta("gen-a", 1), null);
        finds(this.cosmos.contexts, "c.kind != 'meta'", CosmosMemoryContainers.DOCUMENT, List.of(entry("gen-a", 0,
                CURRENCY)));

        assertThat(this.repository.findById(BILLING)).isEmpty();
    }

    @Test
    void aReadThatASaveOvertookReadsAgainAndLeavesOutLaterAdditions() {
        reads(this.cosmos.contexts, "meta", meta("gen-a", 1), meta("gen-b", 2));
        finds(this.cosmos.contexts, "c.kind != 'meta'", CosmosMemoryContainers.DOCUMENT,
                List.of(entry("gen-b", 1, REGION), entry("gen-b", 0, CURRENCY), entry("gen-b", 2, REGION),
                        binding("gen-b", 0, "currency", CURRENCY)));

        assertThat(this.repository.findById(BILLING)).hasValueSatisfying(context -> {
            assertThat(context.entries()).containsExactly(CURRENCY, REGION);
            assertThat(context.bindings()).containsOnly(Map.entry("currency", CURRENCY));
        });
    }

    @Test
    void aDeleteThatRacedAnotherWriterOrFoundItGoneReadsAgain() {
        reads(this.cosmos.contexts, "meta", meta("gen-a", 1), null);
        given(this.cosmos.contexts.deleteItem(eq("meta"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(error(412));

        assertThatNoException().isThrownBy(() -> this.repository.delete(new MemoryContext(BILLING)));

        reads(this.cosmos.contexts, "meta", meta("gen-a", 1), null);
        given(this.cosmos.contexts.deleteItem(eq("meta"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(error(404));

        assertThatNoException().isThrownBy(() -> this.repository.delete(new MemoryContext(BILLING)));
    }

    @Test
    void aDeleteThatKeepsRacingGivesUpAfterFiftyAttempts() {
        CosmosException raced = error(412);
        reads(this.cosmos.contexts, "meta", meta("gen-a", 1));
        given(this.cosmos.contexts.deleteItem(eq("meta"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(raced);

        assertThatIllegalStateException().isThrownBy(() -> this.repository.delete(new MemoryContext(BILLING)))
                .withMessage("Memory context 'product:billing' could not be written")
                .withCause(raced);
        verify(this.cosmos.contexts, times(50)).deleteItem(eq("meta"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class));
    }

    @Test
    void aDeleteFailingForAnyOtherReasonSaysWhichContext() {
        CosmosException unavailable = error(503);
        reads(this.cosmos.contexts, "meta", meta("gen-a", 1));
        given(this.cosmos.contexts.deleteItem(eq("meta"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(unavailable);

        assertThatIllegalStateException().isThrownBy(() -> this.repository.delete(new MemoryContext(BILLING)))
                .withMessage("Memory context 'product:billing' could not be written")
                .withCause(unavailable);
    }

    private static Stored meta(String generation, long next) {
        return CosmosMocks.stored(Map.of("id", "meta", "context", BILLING.value(), "kind", "meta", "generation",
                generation, "next", next), "meta-" + generation);
    }

    private static Map<String, Object> entry(String generation, long position, ContextEntry entry) {
        Map<String, Object> document = MemoryDocuments.contextEntry(entry);
        document.put("kind", "entry");
        document.put("generation", generation);
        document.put("position", position);
        return document;
    }

    private static Map<String, Object> binding(String generation, long position, String name, ContextEntry entry) {
        Map<String, Object> document = MemoryDocuments.contextEntry(entry);
        document.put("kind", "binding");
        document.put("generation", generation);
        document.put("name", name);
        document.put("position", position);
        return document;
    }
}
