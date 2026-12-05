package com.davidparry.factory.adapter.aws;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Writes that race another writer, which an emulator cannot stage on demand. DynamoDB's answers are mocked. */
class DynamoPropositionRepositoryTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-00000000002a");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final DynamoDbClient dynamo = mock(DynamoDbClient.class, CALLS_REAL_METHODS);

    private final DynamoPropositionRepository repository = new DynamoPropositionRepository(
            new DynamoMemoryTables(this.dynamo, "factory"));

    @Test
    void aCancelledInsertIsNotWrittenUnlessItsSubjectWasTaken() {
        doThrow(cancelled("TransactionConflict", "None")).when(this.dynamo)
                .transactWriteItems(any(TransactWriteItemsRequest.class));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.repository.save(stated("qa:currency").withStatus(PropositionStatus.SUPERSEDED)))
                .withMessage("Proposition in context 'product:billing' could not be written")
                .withCauseInstanceOf(TransactionCanceledException.class);
        assertThatIllegalStateException().isThrownBy(() -> this.repository.save(stated("qa:currency")))
                .withMessage("Proposition in context 'product:billing' could not be written");
    }

    @Test
    void anUpdateThatLostTheVersionItReadReadsAgainAndWrites() {
        Proposition stored = stated("qa:currency").withId(ID);
        Proposition moved = stated("qa:invoice-currency").withId(ID);
        doReturn(found(stored, 1), found(stored, 2)).when(this.dynamo).getItem(any(GetItemRequest.class));
        doThrow(cancelled("ConditionalCheckFailed", "None", "None"))
                .doReturn(TransactWriteItemsResponse.builder().build())
                .when(this.dynamo).transactWriteItems(any(TransactWriteItemsRequest.class));

        assertThat(this.repository.save(moved)).isEqualTo(moved);
        verify(this.dynamo, times(2)).transactWriteItems(any(TransactWriteItemsRequest.class));
    }

    @Test
    void anUpdateThatKeepsLosingGivesUpAfterTenAttempts() {
        Proposition stored = stated("qa:currency").withId(ID);
        doReturn(found(stored, 1)).when(this.dynamo).getItem(any(GetItemRequest.class));
        doThrow(cancelled("ConditionalCheckFailed")).when(this.dynamo)
                .transactWriteItems(any(TransactWriteItemsRequest.class));

        assertThatIllegalStateException().isThrownBy(() -> this.repository.save(stored.withLevel(2)))
                .withMessage("Proposition in context 'product:billing' could not be written");
        verify(this.dynamo, times(10)).transactWriteItems(any(TransactWriteItemsRequest.class));
    }

    @Test
    void aTouchOnAPropositionRemovedSinceTheIndexNamedItIsIgnored() {
        doReturn(QueryResponse.builder()
                .items(Map.of("context", AttributeValue.fromS(BILLING.value()), "sk", AttributeValue.fromS("P#" + ID),
                        "id", AttributeValue.fromS(ID.toString())))
                .build()).when(this.dynamo).query(any(QueryRequest.class));
        doThrow(ConditionalCheckFailedException.builder().message("gone").build()).when(this.dynamo)
                .updateItem(any(UpdateItemRequest.class));

        this.repository.touchAccessed(List.of(ID), NOW);

        verify(this.dynamo).updateItem(any(UpdateItemRequest.class));
    }

    private static Proposition stated(String subject) {
        return Proposition.stated(BILLING, subject, "Q: currency? A: EUR", KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false,
                null, "human:human", NOW);
    }

    private static GetItemResponse found(Proposition proposition, long version) {
        Map<String, AttributeValue> item = DynamoItems.item(MemoryDocuments.proposition(proposition));
        item.put("sk", AttributeValue.fromS("P#" + proposition.id()));
        item.put("version", AttributeValue.fromN(Long.toString(version)));
        return GetItemResponse.builder().item(item).build();
    }

    static TransactionCanceledException cancelled(String... codes) {
        return TransactionCanceledException.builder()
                .cancellationReasons(Arrays.stream(codes).map(code -> CancellationReason.builder().code(code).build())
                        .toList())
                .build();
    }
}
