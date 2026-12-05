package com.davidparry.factory.adapter.aws;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;

import static com.davidparry.factory.adapter.aws.DynamoPropositionRepositoryTest.cancelled;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** A context read or written while another writer moves it, which an emulator cannot stage on demand. */
class DynamoContextRepositoryTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final ContextEntry CURRENCY = answer("Q: currency? A: EUR");

    private static final ContextEntry SCOPE = answer("Q: scope? A: invoices");

    private final DynamoDbClient dynamo = mock(DynamoDbClient.class, CALLS_REAL_METHODS);

    private final DynamoContextRepository repository = new DynamoContextRepository(
            new DynamoMemoryTables(this.dynamo, "factory"));

    @Test
    void aSaveWhoseMetaCannotBeWrittenFailsAndOneThatReplacedNothingRemovesNothing() {
        doReturn(BatchWriteItemResponse.builder().build()).when(this.dynamo).batchWriteItem(any(BatchWriteItemRequest.class));
        doThrow(SdkException.builder().message("throttled").build())
                .doReturn(PutItemResponse.builder().build())
                .when(this.dynamo).putItem(any(PutItemRequest.class));
        MemoryContext context = new MemoryContext(BILLING);
        context.add(CURRENCY);

        assertThatIllegalStateException().isThrownBy(() -> this.repository.save(context))
                .withMessage("Memory context 'product:billing' could not be written")
                .withCauseInstanceOf(SdkException.class);
        assertThat(this.repository.save(new MemoryContext(BILLING)).entries()).isEmpty();
        verify(this.dynamo, never()).query(any(QueryRequest.class));
    }

    @Test
    void anAdditionThatKeepsCollidingGivesUpAfterFiftyAttempts() {
        doReturn(GetItemResponse.builder().build()).when(this.dynamo).getItem(any(GetItemRequest.class));
        doThrow(cancelled("ConditionalCheckFailed", "None")).when(this.dynamo)
                .transactWriteItems(any(TransactWriteItemsRequest.class));

        assertThatIllegalStateException().isThrownBy(() -> this.repository.addEntries(BILLING, List.of(CURRENCY)))
                .withMessage("Memory context 'product:billing' could not be written");
        verify(this.dynamo, times(50)).transactWriteItems(any(TransactWriteItemsRequest.class));
    }

    @Test
    void anEntryHeldBackFromABatchReadIsAskedForAgain() {
        doReturn(meta("g1", 1)).when(this.dynamo).getItem(any(GetItemRequest.class));
        Map<String, AttributeValue> key = Map.of("context", AttributeValue.fromS(BILLING.value()), "sk",
                AttributeValue.fromS("G#g1#E#" + MemoryDocuments.contentKey(CURRENCY)));
        doReturn(BatchGetItemResponse.builder()
                        .unprocessedKeys(Map.of("factory-contexts", KeysAndAttributes.builder().keys(key).build()))
                        .build(),
                BatchGetItemResponse.builder()
                        .responses(Map.of("factory-contexts", List.of(Map.of("contentKey",
                                AttributeValue.fromS(MemoryDocuments.contentKey(CURRENCY))))))
                        .build())
                .when(this.dynamo).batchGetItem(any(BatchGetItemRequest.class));

        assertThat(this.repository.addEntries(BILLING, List.of(CURRENCY))).isZero();
        verify(this.dynamo, times(2)).batchGetItem(any(BatchGetItemRequest.class));
    }

    @Test
    void aReadKeepsOnlyTheEntriesMetaCountedAndReadsAgainWhileTheGenerationMoves() {
        doReturn(meta("g1", 1), meta("g2", 1), meta("g2", 1), meta("g2", 1)).when(this.dynamo)
                .getItem(any(GetItemRequest.class));
        doReturn(QueryResponse.builder().items(entry("g2", 0, CURRENCY), entry("g2", 1, SCOPE)).build())
                .when(this.dynamo).query(any(QueryRequest.class));

        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).containsExactly(CURRENCY);
        verify(this.dynamo, times(2)).query(any(QueryRequest.class));
    }

    @Test
    void aContextRemovedWhileItIsReadIsNotFound() {
        doReturn(meta("g1", 1), GetItemResponse.builder().build()).when(this.dynamo).getItem(any(GetItemRequest.class));
        doReturn(QueryResponse.builder().items(entry("g1", 0, CURRENCY)).build()).when(this.dynamo)
                .query(any(QueryRequest.class));

        assertThat(this.repository.findById(BILLING)).isEmpty();
    }

    @Test
    void aGenerationThatNeverHoldsStillIsReadAsTheLastTryFoundIt() {
        doAnswer((Answer<GetItemResponse>) call -> meta(UUID.randomUUID().toString(), 1)).when(this.dynamo)
                .getItem(any(GetItemRequest.class));
        doReturn(QueryResponse.builder().items(entry("g1", 0, CURRENCY)).build()).when(this.dynamo)
                .query(any(QueryRequest.class));

        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).containsExactly(CURRENCY);
        verify(this.dynamo, times(50)).query(any(QueryRequest.class));
    }

    private static ContextEntry answer(String payload) {
        return new ContextEntry(MemoryId.PRIOR_QA, "String", payload, "human:human", 1_761_739_200_123L);
    }

    private static GetItemResponse meta(String generation, long next) {
        return GetItemResponse.builder()
                .item(Map.of("context", AttributeValue.fromS(BILLING.value()), "sk", AttributeValue.fromS("META"),
                        "generation", AttributeValue.fromS(generation), "next", AttributeValue.fromN(Long.toString(next))))
                .build();
    }

    private static Map<String, AttributeValue> entry(String generation, long position, ContextEntry entry) {
        Map<String, AttributeValue> item = new HashMap<>(DynamoItems.item(MemoryDocuments.contextEntry(entry)));
        item.put("context", AttributeValue.fromS(BILLING.value()));
        item.put("sk", AttributeValue.fromS("G#" + generation + "#E#" + MemoryDocuments.contentKey(entry)));
        item.put("contentKey", AttributeValue.fromS(MemoryDocuments.contentKey(entry)));
        item.put("position", AttributeValue.fromN(Long.toString(position)));
        return item;
    }
}
