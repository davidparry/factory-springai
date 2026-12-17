package com.davidparry.factory.adapter.aws;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.UpdateTimeToLiveRequest;
import software.amazon.awssdk.services.dynamodb.waiters.DynamoDbWaiter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** The limits are checked before anything is sent, and DynamoDB's answers are mocked. */
class DynamoMemoryTablesTest {

    private final DynamoDbClient dynamo = mock(DynamoDbClient.class);

    private final DynamoMemoryTables tables = new DynamoMemoryTables(this.dynamo, "factory");

    @AfterEach
    void close() {
        this.tables.close();
    }

    @Test
    void everyTableIsNamedFromThePrefix() {
        assertThat(List.of(this.tables.board(), this.tables.contexts(), this.tables.propositions(), this.tables.locks(),
                this.tables.episodes())).containsExactly("factory-board", "factory-contexts", "factory-propositions",
                        "factory-context-locks", "factory-episodes");
    }

    @Test
    void tablesThatAlreadyExistAreWaitedForAndLeftAsTheyAre() {
        given(this.dynamo.createTable(any(CreateTableRequest.class)))
                .willThrow(ResourceInUseException.builder().message("Table already exists").build());
        given(this.dynamo.waiter()).willReturn(mock(DynamoDbWaiter.class));

        assertThat(DynamoMemoryTables.ensured(this.dynamo, "factory").board()).isEqualTo("factory-board");

        verify(this.dynamo, times(5)).createTable(any(CreateTableRequest.class));
        verify(this.dynamo, never()).updateTimeToLive(anyTimeToLive());
        verify(this.dynamo, never()).close();
    }

    @Test
    void aClientWhoseTablesCannotBeCreatedIsClosed() {
        DynamoDbException denied = (DynamoDbException) DynamoDbException.builder().message("AccessDenied").build();
        given(this.dynamo.createTable(any(CreateTableRequest.class))).willThrow(denied);

        assertThatThrownBy(() -> DynamoMemoryTables.ensured(this.dynamo, "factory")).isSameAs(denied);
        verify(this.dynamo).close();
    }

    @Test
    void writesDynamodbKeptBackAreSentAgainUntilItGivesUp() {
        given(this.dynamo.batchWriteItem(anyBatch())).willAnswer(keptBack(1));

        this.tables.putAll("factory-board", List.of(Map.of("work", AttributeValue.fromS("w"))));

        verify(this.dynamo, times(2)).batchWriteItem(anyBatch());

        given(this.dynamo.batchWriteItem(anyBatch())).willAnswer(keptBack(Integer.MAX_VALUE));
        assertThatIllegalStateException()
                .isThrownBy(() -> this.tables.deleteAll("factory-board", List.of(Map.of("work", AttributeValue.fromS("w")))))
                .withMessage("DynamoDB kept back part of a batch write to factory-board");
    }

    /** Keeps back every write it is sent for {@code times} calls, then takes them all. */
    private static Answer<BatchWriteItemResponse> keptBack(int times) {
        AtomicInteger calls = new AtomicInteger();
        return call -> {
            Consumer<BatchWriteItemRequest.Builder> request = call.getArgument(0);
            BatchWriteItemRequest.Builder sent = BatchWriteItemRequest.builder();
            request.accept(sent);
            return calls.getAndIncrement() < times
                    ? BatchWriteItemResponse.builder().unprocessedItems(sent.build().requestItems()).build()
                    : BatchWriteItemResponse.builder().build();
        };
    }

    @SuppressWarnings("unchecked")
    private static Consumer<BatchWriteItemRequest.Builder> anyBatch() {
        return any(Consumer.class);
    }

    @SuppressWarnings("unchecked")
    private static Consumer<UpdateTimeToLiveRequest.Builder> anyTimeToLive() {
        return any(Consumer.class);
    }

    @Test
    void aPrefixDynamodbCannotNameATableWithIsRefused() {
        for (String prefix : new String[] { null, "", "has space", "brace{", "x".repeat(201) }) {
            assertThatIllegalArgumentException().isThrownBy(() -> DynamoMemoryTables.open(
                    AwsEndpoint.of("http://localhost:1", "us-east-1", "test", "test"), prefix));
        }
    }

    @Test
    void moreWritesThanATransactionTakesAreRefused() {
        List<TransactWriteItem> writes = Collections.nCopies(101, put("small"));

        assertThatIllegalArgumentException().isThrownBy(() -> this.tables.transact(writes, "An append to work 'w'"))
                .withMessage("An append to work 'w' needs 101 writes, but a DynamoDB transaction takes at most 100, and "
                        + "splitting it would lose all-or-nothing");
    }

    @Test
    void anItemOverFourHundredKilobytesIsRefusedWithoutItsContent() {
        String payload = "SECRET" + "x".repeat(DynamoMemoryTables.MAX_ITEM_BYTES);

        assertThatIllegalArgumentException().isThrownBy(() -> this.tables.transact(List.of(put(payload)), "Work 'w'"))
                .withMessageStartingWith("Work 'w' holds an item of 401 KB")
                .withMessageNotContaining("SECRET");
    }

    @Test
    void moreThanFourMegabytesInOneTransactionIsRefused() {
        List<TransactWriteItem> writes = Collections.nCopies(11, put("x".repeat(390 * 1024)));

        assertThatIllegalArgumentException().isThrownBy(() -> this.tables.transact(writes, "Work 'w'"))
                .withMessageContaining("takes at most 4 MB");
    }

    @Test
    void aCancelledTransactionTellsWhichConditionFailed() {
        TransactionCanceledException cancelled = TransactionCanceledException.builder()
                .cancellationReasons(CancellationReason.builder().code("None").build(),
                        CancellationReason.builder().code("ConditionalCheckFailed").build())
                .build();

        assertThat(DynamoMemoryTables.conditionFailed(cancelled, 0)).isFalse();
        assertThat(DynamoMemoryTables.conditionFailed(cancelled, 1)).isTrue();
        assertThat(DynamoMemoryTables.conditionFailed(cancelled, 2)).isFalse();
    }

    @Test
    void anInterruptedPauseGivesUpAndKeepsTheInterrupt() {
        Thread.currentThread().interrupt();
        try {
            assertThatIllegalStateException().isThrownBy(() -> DynamoMemoryTables.pause(1));
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
    }

    private static TransactWriteItem put(String payload) {
        return TransactWriteItem.builder()
                .put(put -> put.tableName("factory-board")
                        .item(Map.of("work", AttributeValue.fromS("w"), "payload", AttributeValue.fromS(payload))))
                .build();
    }
}
