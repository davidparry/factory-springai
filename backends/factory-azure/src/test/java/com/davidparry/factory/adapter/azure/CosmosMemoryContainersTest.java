package com.davidparry.factory.adapter.azure;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.CosmosException;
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

    private final CosmosMocks cosmos = new CosmosMocks();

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
        assertThat(List.of(containers.snapshots(), containers.contexts(), containers.propositions()))
                .extracting(CosmosContainer::getId)
                .containsExactly("snapshots", "memory-contexts", "dice-propositions");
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
    void openingCreatesTheDatabaseAndEachContainerPartitionedByItsId() {
        given(this.cosmos.snapshots.getId()).willReturn("snapshots");
        given(this.cosmos.contexts.getId()).willReturn("memory-contexts");
        given(this.cosmos.propositions.getId()).willReturn("dice-propositions");

        assertThat(CosmosMemoryContainers.ensured(this.cosmos.client, "factory-test").name()).isEqualTo("factory-test");

        verify(this.cosmos.client).createDatabaseIfNotExists("factory-test");
        ArgumentCaptor<CosmosContainerProperties> created = ArgumentCaptor.forClass(CosmosContainerProperties.class);
        verify(this.cosmos.database, times(3)).createContainerIfNotExists(created.capture());
        assertThat(created.getAllValues()).extracting(CosmosContainerProperties::getId,
                properties -> properties.getPartitionKeyDefinition().getPaths().get(0))
                .containsExactly(tuple("snapshots", "/id"), tuple("memory-contexts", "/id"),
                        tuple("dice-propositions", "/id"));
        verify(this.cosmos.client, never()).close();
    }

    @Test
    void aClientWhoseContainersCannotBeOpenedIsClosed() {
        CosmosException forbidden = CosmosMocks.error(403, 0);
        given(this.cosmos.client.createDatabaseIfNotExists("factory-test")).willThrow(forbidden);

        assertThatThrownBy(() -> CosmosMemoryContainers.ensured(this.cosmos.client, "factory-test")).isSameAs(forbidden);
        verify(this.cosmos.client).close();
        assertThatIllegalArgumentException().isThrownBy(() -> CosmosMemoryContainers.ensured(this.cosmos.client, "a/b"));
        verify(this.cosmos.client, times(2)).close();
    }

    @Test
    void closingClosesTheClient() {
        this.cosmos.containers.close();

        verify(this.cosmos.client).close();
    }

    @Test
    void aMissingDocumentReadsAsNoneButAMissingContainerFails() {
        CosmosMocks.reads(this.cosmos.contexts, "product:billing", (CosmosMemoryContainers.Stored) null);
        assertThat(this.cosmos.containers.read(this.cosmos.contexts, "product:billing")).isNull();

        CosmosException gone = CosmosMocks.error(404, 1003);
        given(this.cosmos.contexts.readItem(eq("product:billing"), any(PartitionKey.class),
                eq(CosmosMemoryContainers.DOCUMENT))).willThrow(gone);
        assertThatThrownBy(() -> this.cosmos.containers.read(this.cosmos.contexts, "product:billing")).isSameAs(gone);
    }

    @Test
    void aCreationThatFindsTheIdTakenIsRefusedAndAnyOtherFailureIsThrown() {
        Map<String, Object> document = Map.of("id", "work-1", "version", 1);
        given(this.cosmos.snapshots.createItem(eq(document), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(CosmosMocks.error(409, 0));
        assertThat(this.cosmos.containers.create(this.cosmos.snapshots, document, "A save")).isFalse();

        CosmosException throttled = CosmosMocks.error(429, 0);
        given(this.cosmos.snapshots.createItem(eq(document), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(throttled);
        assertThatThrownBy(() -> this.cosmos.containers.create(this.cosmos.snapshots, document, "A save"))
                .isSameAs(throttled);
    }

    @Test
    void aReplacementRacedByAnotherWriterIsRefusedAndAnyOtherFailureIsThrown() {
        Map<String, Object> document = Map.of("id", "work-1", "version", 2);
        given(this.cosmos.snapshots.replaceItem(eq(document), eq("work-1"), any(PartitionKey.class),
                any(CosmosItemRequestOptions.class)))
                .willThrow(CosmosMocks.error(412, 0), CosmosMocks.error(404, 0), CosmosMocks.error(503, 0));

        assertThat(this.cosmos.containers.replace(this.cosmos.snapshots, document, "e1", "A save")).as("changed").isFalse();
        assertThat(this.cosmos.containers.replace(this.cosmos.snapshots, document, "e1", "A save")).as("deleted").isFalse();
        assertThatThrownBy(() -> this.cosmos.containers.replace(this.cosmos.snapshots, document, "e1", "A save"))
                .isInstanceOf(CosmosException.class);
    }

    @Test
    void aDocumentAlreadyGoneIsLeftAloneButAFailedDeleteIsThrown() {
        given(this.cosmos.snapshots.deleteItem(eq("gone"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(CosmosMocks.error(404, 0));
        this.cosmos.containers.delete(this.cosmos.snapshots, "gone");

        CosmosException unavailable = CosmosMocks.error(503, 0);
        given(this.cosmos.snapshots.deleteItem(eq("kept"), any(PartitionKey.class), any(CosmosItemRequestOptions.class)))
                .willThrow(unavailable);
        assertThatThrownBy(() -> this.cosmos.containers.delete(this.cosmos.snapshots, "kept")).isSameAs(unavailable);
    }

    @Test
    void aDocumentOverTwoMegabytesIsRefusedWithoutItsContent() {
        Map<String, Object> document = Map.of("payload", "SECRET_PAYLOAD" + "x".repeat(2 * 1024 * 1024));

        assertThatIllegalArgumentException().isThrownBy(() -> CosmosMemoryContainers.checked(document, "A save"))
                .withMessage("A save holds a document of 2049 KB, but a Cosmos DB document holds at most 2 MB");
        assertThat(CosmosMemoryContainers.checked(Map.of("payload", "é"), "A save")).as("UTF-8 bytes").isEqualTo(16);
    }

    @Test
    void aValueJsonCannotWriteIsRefusedBeforeItIsSent() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> CosmosMemoryContainers.checked(Map.of("payload", new Object()), "A save"))
                .withMessage("A save holds a value Cosmos DB cannot store");
    }

    @Test
    void numbersAreReadAsCosmosReturnsThem() {
        assertThat(CosmosMemoryContainers.number(Map.of("version", 7), "version")).isEqualTo(7);
        assertThat(CosmosMemoryContainers.number(Map.of("version", 1_790_000_000_000L), "version"))
                .isEqualTo(1_790_000_000_000L);
        assertThat(CosmosMocks.stored(Map.of("version", 3), "e1").number("version")).isEqualTo(3);
        assertThatIllegalStateException()
                .isThrownBy(() -> CosmosMemoryContainers.number(Map.of("version", "7"), "version"))
                .withMessage("A stored memory document has no number version");
    }
}
