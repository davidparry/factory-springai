package com.davidparry.factory.adapter.azure;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchOperationResult;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class CosmosMemoryContainersTest {

    private final CosmosClient client = mock(CosmosClient.class);

    private final CosmosContainer container = mock(CosmosContainer.class);

    @Test
    void theContainersLiveInTheNamedDatabase() {
        CosmosDatabase database = mock(CosmosDatabase.class);
        given(this.client.getDatabase("factory-test")).willReturn(database);
        given(database.getContainer(anyString())).willAnswer(call -> {
            CosmosContainer named = mock(CosmosContainer.class);
            given(named.getId()).willReturn(call.getArgument(0));
            return named;
        });

        CosmosMemoryContainers containers = new CosmosMemoryContainers(this.client, "factory-test");

        assertThat(containers.name()).isEqualTo("factory-test");
        assertThat(containers.database()).isSameAs(database);
        assertThat(List.of(containers.board(), containers.contexts(), containers.propositions(), containers.locks(),
                containers.episodes()))
                .extracting(CosmosContainer::getId)
                .containsExactly("board", "contexts", "propositions", "context-locks", "episodes");
    }

    @Test
    void aDatabaseNameCosmosWouldRefuseIsRefusedFirst() {
        for (String name : new String[] { null, "", "has/slash", "has#hash", "has space", "x".repeat(256) }) {
            assertThatIllegalArgumentException().isThrownBy(() -> new CosmosMemoryContainers(this.client, name))
                    .withMessageContaining("database name");
        }
        verifyNoInteractions(this.client);
    }

    @Test
    void aBatchOverAHundredOperationsIsRefusedBeforeItIsSent() {
        CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey("work-1"));
        for (int i = 0; i < 101; i++) {
            batch.createItemOperation(Map.of("id", "entry-" + i, "payload", "SECRET_PAYLOAD"));
        }

        assertThatIllegalArgumentException().isThrownBy(() -> containers().execute(this.container, batch, "An append"))
                .withMessage("An append needs 101 operations, but a Cosmos DB batch takes at most 100, and splitting "
                        + "it would lose all-or-nothing");
        verifyNoInteractions(this.container);
    }

    @Test
    void aBatchOverTwoMegabytesIsRefusedBeforeItIsSent() {
        CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey("work-1"));
        for (int i = 0; i < 3; i++) {
            batch.createItemOperation(Map.of("id", "entry-" + i, "payload", "x".repeat(700 * 1024)));
        }

        assertThatIllegalArgumentException().isThrownBy(() -> containers().execute(this.container, batch, "An append"))
                .withMessageStartingWith("An append writes 2101 KB, but a Cosmos DB batch takes at most 2 MB");
        verifyNoInteractions(this.container);
    }

    @Test
    void aDocumentOverTwoMegabytesIsRefusedWithoutItsContent() {
        Map<String, Object> document = Map.of("payload", "SECRET_PAYLOAD" + "x".repeat(2 * 1024 * 1024));

        assertThatIllegalArgumentException().isThrownBy(() -> CosmosMemoryContainers.checked(document, "An append"))
                .withMessage("An append holds a document of 2049 KB, but a Cosmos DB document holds at most 2 MB");
        assertThat(CosmosMemoryContainers.checked(Map.of("payload", "é"), "An append")).as("UTF-8 bytes").isEqualTo(16);
    }

    @Test
    void aBatchFailureNamesTheOperationThatFailedIt() {
        CosmosBatchResponse stale = response(412, 412, 424);
        CosmosBatchResponse duplicate = response(409, 424, 409);
        CosmosBatchResponse throttled = response(429);

        assertThat(CosmosMemoryContainers.refused(stale, 0, 412)).isTrue();
        assertThat(CosmosMemoryContainers.refused(duplicate, 1, 409)).isTrue();
        assertThat(CosmosMemoryContainers.refused(duplicate, 0, 409)).isFalse();
        assertThat(CosmosMemoryContainers.refused(throttled, 0, 429)).isFalse();
        assertThat(CosmosMemoryContainers.raced(stale)).isTrue();
        assertThat(CosmosMemoryContainers.raced(duplicate)).isTrue();
        assertThat(CosmosMemoryContainers.raced(throttled)).isFalse();
        assertThat(CosmosMemoryContainers.failure("An append to work 'work-1'", throttled))
                .hasMessage("An append to work 'work-1' was refused by Cosmos DB with status 429");
    }

    @Test
    void onlyAMissingDocumentCountsAsAbsent() {
        assertThat(CosmosMemoryContainers.missingDocument(cosmosError(404, 0))).isTrue();
        assertThat(CosmosMemoryContainers.missingDocument(cosmosError(404, 1003))).as("the container is gone").isFalse();
        assertThat(CosmosMemoryContainers.missingDocument(cosmosError(412, 0))).isFalse();
    }

    @Test
    void numbersAreReadAsCosmosReturnsThem() {
        assertThat(CosmosMemoryContainers.number(Map.of("next", 7), "next")).isEqualTo(7);
        assertThat(CosmosMemoryContainers.number(Map.of("next", 1_790_000_000_000L), "next")).isEqualTo(1_790_000_000_000L);
        assertThatIllegalStateException().isThrownBy(() -> CosmosMemoryContainers.number(Map.of("next", "7"), "next"))
                .withMessageContaining("next");
    }

    @Test
    void openingCreatesTheDatabaseAndEachContainerWithItsPartitionKey() {
        CosmosMocks cosmos = new CosmosMocks();
        given(cosmos.board.getId()).willReturn("board");
        given(cosmos.contexts.getId()).willReturn("contexts");
        given(cosmos.propositions.getId()).willReturn("propositions");
        given(cosmos.locks.getId()).willReturn("context-locks");
        given(cosmos.episodes.getId()).willReturn("episodes");

        assertThat(CosmosMemoryContainers.ensured(cosmos.client, "factory-test").name()).isEqualTo("factory-test");

        verify(cosmos.client).createDatabaseIfNotExists("factory-test");
        ArgumentCaptor<CosmosContainerProperties> created = ArgumentCaptor.forClass(CosmosContainerProperties.class);
        verify(cosmos.database, times(5)).createContainerIfNotExists(created.capture());
        assertThat(created.getAllValues()).extracting(CosmosContainerProperties::getId,
                properties -> properties.getPartitionKeyDefinition().getPaths().get(0))
                .containsExactly(tuple("board", "/work"), tuple("contexts", "/context"),
                        tuple("propositions", "/context"), tuple("context-locks", "/context"),
                        tuple("episodes", "/partition"));
        assertThat(created.getAllValues().get(3).getDefaultTimeToLiveInSeconds()).as("leases expire by their ttl")
                .isEqualTo(-1);
        verify(cosmos.client, never()).close();
    }

    @Test
    void aClientWhoseContainersCannotBeOpenedIsClosed() {
        CosmosMocks cosmos = new CosmosMocks();
        CosmosException forbidden = CosmosMocks.error(403);
        given(cosmos.client.createDatabaseIfNotExists("factory-test")).willThrow(forbidden);

        assertThatThrownBy(() -> CosmosMemoryContainers.ensured(cosmos.client, "factory-test")).isSameAs(forbidden);
        verify(cosmos.client).close();

        assertThatIllegalArgumentException().isThrownBy(() -> CosmosMemoryContainers.ensured(cosmos.client, "a/b"));
        verify(cosmos.client, times(2)).close();
    }

    @Test
    void documentsOverOneBatchAreCreatedInSeveral() {
        Map<String, Object> large = Map.of("payload", "x".repeat(1200 * 1024));
        given(this.container.executeCosmosBatch(any(CosmosBatch.class))).willReturn(CosmosMocks.batch(200));

        containers().createAll(this.container, "work-1", List.of(large, large), "A save");

        verify(this.container, times(2)).executeCosmosBatch(any(CosmosBatch.class));
    }

    @Test
    void aRefusedCreationNamesTheStatusAndNotTheDocuments() {
        given(this.container.executeCosmosBatch(any(CosmosBatch.class))).willReturn(CosmosMocks.batch(429, 429));

        assertThatIllegalStateException()
                .isThrownBy(() -> containers().createAll(this.container, "work-1",
                        List.of(Map.of("payload", "SECRET_PAYLOAD")), "A save"))
                .withMessage("A save was refused by Cosmos DB with status 429");
    }

    @Test
    void aRefusedBatchDeleteFallsBackToDeletingOneAtATime() {
        given(this.container.executeCosmosBatch(any(CosmosBatch.class))).willReturn(CosmosMocks.batch(404, 404, 424));
        given(this.container.deleteItem(eq("gone"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(CosmosMocks.error(404));

        containers().deleteAll(this.container, "work-1", List.of("gone", "kept"), "A cleanup");

        verify(this.container).deleteItem(eq("kept"), any(PartitionKey.class), any(CosmosItemRequestOptions.class));

        CosmosException unavailable = CosmosMocks.error(503);
        given(this.container.deleteItem(eq("kept"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(unavailable);
        assertThatThrownBy(() -> containers().deleteAll(this.container, "work-1", List.of("gone", "kept"), "A cleanup"))
                .isSameAs(unavailable);
    }

    @Test
    void aValueJsonCannotWriteIsRefusedBeforeItIsSent() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> CosmosMemoryContainers.checked(Map.of("payload", new Object()), "An append"))
                .withMessage("An append holds a value Cosmos DB cannot store");
    }

    @Test
    void theFailedOperationIsTheFirstToFailOnItsOwn() {
        assertThat(CosmosMemoryContainers.raced(response(409, 201, 409))).isTrue();
        assertThat(CosmosMemoryContainers.failure("A save", response(400, 201, 424))).hasMessageEndingWith("status 400");
    }

    @Test
    void aStoredDocumentMissingAFieldSaysWhichOne() {
        CosmosMemoryContainers.Stored lease = new CosmosMemoryContainers.Stored(Map.of("owner", "instance-a"), "e1");

        assertThat(lease.text("owner")).isEqualTo("instance-a");
        assertThatIllegalStateException().isThrownBy(() -> lease.text("generation"))
                .withMessage("A stored memory document has no generation");
    }

    @Test
    void anInterruptedPauseKeepsTheInterrupt() {
        Thread.currentThread().interrupt();
        try {
            assertThatIllegalStateException().isThrownBy(() -> CosmosMemoryContainers.pause(1))
                    .withMessageContaining("Interrupted");
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
    }

    private CosmosMemoryContainers containers() {
        given(this.client.getDatabase(anyString())).willReturn(mock(CosmosDatabase.class));
        return new CosmosMemoryContainers(this.client, "factory-test");
    }

    private static CosmosBatchResponse response(int status, int... results) {
        CosmosBatchResponse response = mock(CosmosBatchResponse.class);
        given(response.getStatusCode()).willReturn(status);
        List<CosmosBatchOperationResult> operations = new ArrayList<>();
        for (int result : results) {
            CosmosBatchOperationResult operation = mock(CosmosBatchOperationResult.class);
            given(operation.getStatusCode()).willReturn(result);
            operations.add(operation);
        }
        given(response.getResults()).willReturn(operations);
        return response;
    }

    private static CosmosException cosmosError(int status, int subStatus) {
        CosmosException error = mock(CosmosException.class);
        given(error.getStatusCode()).willReturn(status);
        given(error.getSubStatusCode()).willReturn(subStatus);
        return error;
    }
}
