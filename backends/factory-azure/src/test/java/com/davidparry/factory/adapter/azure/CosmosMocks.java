package com.davidparry.factory.adapter.azure;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.PartitionKey;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;

import static org.mockito.Answers.RETURNS_DEFAULTS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

/**
 * {@link CosmosMemoryContainers} over mocked containers, for the races and failures a single
 * Floci instance cannot be made to produce on cue. The responses and errors answer from the moment
 * they are made, so they can be built inside another stubbing.
 */
final class CosmosMocks {

    final CosmosClient client = mock(CosmosClient.class);

    final CosmosDatabase database = mock(CosmosDatabase.class);

    final CosmosContainer snapshots = mock(CosmosContainer.class);

    final CosmosContainer contexts = mock(CosmosContainer.class);

    final CosmosContainer propositions = mock(CosmosContainer.class);

    final CosmosMemoryContainers containers;

    CosmosMocks() {
        given(this.client.getDatabase("factory-test")).willReturn(this.database);
        given(this.database.getContainer("snapshots")).willReturn(this.snapshots);
        given(this.database.getContainer("memory-contexts")).willReturn(this.contexts);
        given(this.database.getContainer("dice-propositions")).willReturn(this.propositions);
        this.containers = new CosmosMemoryContainers(this.client, "factory-test");
    }

    /** Reads of {@code id} return each version in turn and then the last one; a null version is absent. */
    static void reads(CosmosContainer container, String id, Stored... versions) {
        List<Stored> remaining = new ArrayList<>(Arrays.asList(versions));
        given(container.readItem(eq(id), any(PartitionKey.class), eq(CosmosMemoryContainers.DOCUMENT)))
                .willAnswer(call -> {
                    Stored version = remaining.size() > 1 ? remaining.remove(0) : remaining.get(0);
                    if (version == null) {
                        throw error(404, 0);
                    }
                    return item(version.document(), version.etag());
                });
    }

    @SuppressWarnings("unchecked")
    static <T> CosmosItemResponse<T> item(T document, String etag) {
        return mock(CosmosItemResponse.class, call -> switch (call.getMethod().getName()) {
            case "getItem" -> document;
            case "getETag" -> etag;
            default -> RETURNS_DEFAULTS.answer(call);
        });
    }

    static CosmosException error(int status, int subStatus) {
        return mock(CosmosException.class, call -> switch (call.getMethod().getName()) {
            case "getStatusCode" -> status;
            case "getSubStatusCode" -> subStatus;
            default -> RETURNS_DEFAULTS.answer(call);
        });
    }

    static Stored stored(Map<String, Object> document, String etag) {
        return new Stored(document, etag);
    }
}
