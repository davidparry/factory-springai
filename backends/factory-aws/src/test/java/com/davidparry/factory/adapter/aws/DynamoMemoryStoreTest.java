package com.davidparry.factory.adapter.aws;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static com.davidparry.factory.adapter.aws.DynamoPropositionRepositoryTest.cancelled;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Transactions that collide with another writer on the head. DynamoDB's answers are mocked. */
class DynamoMemoryStoreTest {

    private static final WorkId WORK = new WorkId("work-1");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final DynamoDbClient dynamo = mock(DynamoDbClient.class, CALLS_REAL_METHODS);

    private final DynamoMemoryStore store = new DynamoMemoryStore(new DynamoMemoryTables(this.dynamo, "factory"),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void anAppendCancelledWhileTheHeadMovedIsAConflict() {
        doReturn(head(4)).when(this.dynamo).getItem(any(GetItemRequest.class));
        doThrow(cancelled("None", "ConditionalCheckFailed")).when(this.dynamo)
                .transactWriteItems(any(TransactWriteItemsRequest.class));

        assertThatThrownBy(() -> this.store.append(WORK, 3, Producer.agent("readiness"), List.of(addition())))
                .isInstanceOf(MemoryConflictException.class);
    }

    @Test
    void anAppendThatKeepsCollidingGivesUpAfterTenAttempts() {
        doReturn(head(3)).when(this.dynamo).getItem(any(GetItemRequest.class));
        doThrow(cancelled("TransactionConflict", "None")).when(this.dynamo)
                .transactWriteItems(any(TransactWriteItemsRequest.class));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.store.append(WORK, 3, Producer.agent("readiness"), List.of(addition())))
                .withMessage("The board for work 'work-1' could not be written");
        verify(this.dynamo, times(10)).transactWriteItems(any(TransactWriteItemsRequest.class));
    }

    @Test
    void aHideThatKeepsCollidingGivesUpAfterTenAttempts() {
        MemoryEntry shown = new MemoryEntry(WORK, 2, MemoryId.DECISIONS, "Verdict", "ready", Producer.agent("readiness"),
                NOW, false);
        Map<String, AttributeValue> entry = DynamoItems.item(MemoryDocuments.entry(shown));
        doReturn(head(3)).when(this.dynamo).getItem(GetItemRequest.builder().tableName("factory-board")
                .key(Map.of("work", AttributeValue.fromS("work-1"), "sk", AttributeValue.fromS("HEAD")))
                .consistentRead(true).build());
        doReturn(GetItemResponse.builder().item(entry).build()).when(this.dynamo).getItem(GetItemRequest.builder()
                .tableName("factory-board")
                .key(Map.of("work", AttributeValue.fromS("work-1"), "sk", AttributeValue.fromS("ENTRY#%019d".formatted(2))))
                .consistentRead(true).build());
        doThrow(cancelled("TransactionConflict", "None")).when(this.dynamo)
                .transactWriteItems(any(TransactWriteItemsRequest.class));

        assertThatIllegalStateException().isThrownBy(() -> this.store.hide(WORK, 3, 2))
                .withMessage("The board for work 'work-1' could not be written");
        verify(this.dynamo, times(10)).transactWriteItems(any(TransactWriteItemsRequest.class));
    }

    private static NewEntry addition() {
        return new NewEntry(MemoryId.DECISIONS, "Verdict", "ready");
    }

    private static GetItemResponse head(long head) {
        return GetItemResponse.builder()
                .item(Map.of("work", AttributeValue.fromS("work-1"), "sk", AttributeValue.fromS("HEAD"), "head",
                        AttributeValue.fromN(Long.toString(head))))
                .build();
    }
}
