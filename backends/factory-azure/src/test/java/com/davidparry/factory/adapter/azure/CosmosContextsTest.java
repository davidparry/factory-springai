package com.davidparry.factory.adapter.azure;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.embabel.agent.spi.support.InMemoryContext;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.ContextConflictException;
import com.davidparry.factory.adapter.memory.FactoryContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** The races a single Floci instance cannot be made to lose on cue. */
class CosmosContextsTest {

    private static final String BILLING = "product:billing";

    private final CosmosMocks cosmos = new CosmosMocks();

    private final CosmosContexts contexts = new CosmosContexts(this.cosmos.containers,
            new ContextCodec(JsonMapper.builder().build()));

    @Test
    void aFactoryContextThatLosesTheReplaceToAnotherWriterIsRefused() {
        CosmosMocks.reads(this.cosmos.contexts, BILLING, CosmosMocks.stored(stored(1), "e1"));
        given(this.cosmos.contexts.replaceItem(anyMap(), anyString(), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(CosmosMocks.error(412, 0));

        assertThatThrownBy(() -> this.contexts.save(new FactoryContext(BILLING, 1, List.of("Q: currency? A: EUR"))))
                .isInstanceOf(ContextConflictException.class);
    }

    @Test
    void aFactoryContextWhoseDocumentIsGoneIsRefused() {
        CosmosMocks.reads(this.cosmos.contexts, BILLING, (CosmosMemoryContainers.Stored) null);

        assertThatThrownBy(() -> this.contexts.save(new FactoryContext(BILLING, 1, List.of())))
                .isInstanceOf(ContextConflictException.class);
    }

    @Test
    void anotherContextRetriesAfterLosingTheFirstCreation() {
        CosmosMocks.reads(this.cosmos.contexts, BILLING, null, CosmosMocks.stored(stored(1), "e1"));
        given(this.cosmos.contexts.createItem(anyMap(), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(CosmosMocks.error(409, 0));

        InMemoryContext context = new InMemoryContext(BILLING);
        context.addObject("Q: currency? A: EUR");

        assertThat(((FactoryContext) this.contexts.save(context)).version()).isEqualTo(2);
    }

    @Test
    void anotherContextGivesUpAfterLosingEveryTry() {
        CosmosMocks.reads(this.cosmos.contexts, BILLING, CosmosMocks.stored(stored(4), "e4"));
        given(this.cosmos.contexts.replaceItem(anyMap(), anyString(), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class))).willThrow(CosmosMocks.error(412, 0));

        assertThatThrownBy(() -> this.contexts.save(new InMemoryContext(BILLING)))
                .isInstanceOf(ContextConflictException.class)
                .hasMessageContaining(BILLING);
        verify(this.cosmos.contexts, times(CosmosContexts.TRIES)).replaceItem(anyMap(), anyString(),
                any(PartitionKey.class), any(CosmosItemRequestOptions.class));
    }

    private static Map<String, Object> stored(long version) {
        return Map.of("id", BILLING, "version", version, "objects", List.of());
    }
}
