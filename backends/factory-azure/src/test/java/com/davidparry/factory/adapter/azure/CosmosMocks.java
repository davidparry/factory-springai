package com.davidparry.factory.adapter.azure;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.mockito.invocation.InvocationOnMock;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosBatchOperationResult;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlQuerySpec;
import com.azure.cosmos.util.CosmosPagedIterable;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;

import static org.mockito.Answers.RETURNS_DEFAULTS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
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

    final CosmosContainer board = mock(CosmosContainer.class);

    final CosmosContainer contexts = mock(CosmosContainer.class);

    final CosmosContainer propositions = mock(CosmosContainer.class);

    final CosmosContainer locks = mock(CosmosContainer.class);

    final CosmosContainer episodes = mock(CosmosContainer.class);

    final CosmosMemoryContainers containers;

    CosmosMocks() {
        given(this.client.getDatabase("factory-test")).willReturn(this.database);
        given(this.database.getContainer("board")).willReturn(this.board);
        given(this.database.getContainer("contexts")).willReturn(this.contexts);
        given(this.database.getContainer("propositions")).willReturn(this.propositions);
        given(this.database.getContainer("context-locks")).willReturn(this.locks);
        given(this.database.getContainer("episodes")).willReturn(this.episodes);
        this.containers = new CosmosMemoryContainers(this.client, "factory-test");
    }

    /** Reads of {@code id} return each version in turn and then the last one; a null version is absent. */
    static void reads(CosmosContainer container, String id, Stored... versions) {
        List<Stored> remaining = new ArrayList<>(Arrays.asList(versions));
        given(container.readItem(eq(id), any(PartitionKey.class), eq(CosmosMemoryContainers.DOCUMENT)))
                .willAnswer(call -> {
                    Stored version = remaining.size() > 1 ? remaining.remove(0) : remaining.get(0);
                    if (version == null) {
                        throw error(404);
                    }
                    return item(version.document(), version.etag());
                });
    }

    /** What a query whose text contains {@code sql} and reads {@code type} finds. */
    static <T> void finds(CosmosContainer container, String sql, Class<T> type, List<T> found) {
        given(container.queryItems(argThat((SqlQuerySpec spec) -> spec != null && spec.getQueryText().contains(sql)),
                any(CosmosQueryRequestOptions.class), eq(type))).willAnswer(call -> page(found));
    }

    @SuppressWarnings("unchecked")
    static <T> CosmosItemResponse<T> item(T document, String etag) {
        return mock(CosmosItemResponse.class, call -> switch (call.getMethod().getName()) {
            case "getItem" -> document;
            case "getETag" -> etag;
            default -> RETURNS_DEFAULTS.answer(call);
        });
    }

    /** A batch answered with {@code status}, and each operation's own status in order. */
    static CosmosBatchResponse batch(int status, int... results) {
        List<CosmosBatchOperationResult> operations = Arrays.stream(results)
                .mapToObj(result -> mock(CosmosBatchOperationResult.class, statusOr(result)))
                .toList();
        return mock(CosmosBatchResponse.class, call -> switch (call.getMethod().getName()) {
            case "isSuccessStatusCode" -> status >= 200 && status < 300;
            case "getResults" -> operations;
            default -> statusOr(status).answer(call);
        });
    }

    static CosmosException error(int status) {
        return mock(CosmosException.class, statusOr(status));
    }

    static Stored stored(Map<String, Object> document, String etag) {
        return new Stored(document, etag);
    }

    private static org.mockito.stubbing.Answer<Object> statusOr(int status) {
        return call -> "getStatusCode".equals(call.getMethod().getName()) ? status : RETURNS_DEFAULTS.answer(call);
    }

    @SuppressWarnings("unchecked")
    private static <T> CosmosPagedIterable<T> page(List<T> found) {
        return mock(CosmosPagedIterable.class, (InvocationOnMock call) -> {
            if ("forEach".equals(call.getMethod().getName())) {
                found.forEach((Consumer<? super T>) call.getArgument(0));
                return null;
            }
            return RETURNS_DEFAULTS.answer(call);
        });
    }
}
