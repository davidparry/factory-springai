package com.davidparry.factory.adapter.aws;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

/** A recording that raced another writer, which an emulator cannot stage on demand. DynamoDB's answers are mocked. */
class DynamoEpisodeRepositoryTest {

    private final DynamoDbClient dynamo = mock(DynamoDbClient.class, CALLS_REAL_METHODS);

    private final DynamoEpisodeRepository repository = new DynamoEpisodeRepository(
            new DynamoMemoryTables(this.dynamo, "factory"));

    @Test
    void aRecordingCancelledForAnythingButAKeptIdIsNotWritten() {
        doThrow(DynamoPropositionRepositoryTest.cancelled("TransactionConflict", "None")).when(this.dynamo)
                .transactWriteItems(any(TransactWriteItemsRequest.class));
        Episode episode = new Episode(new MemoryScope("acme", "factory", "Billing", null), AgentId.READINESS, 1,
                new WorkId("work-1"), new StepKey("readiness#1"), 1, 1, EpisodeOutcome.SUCCEEDED, null, List.of(2L),
                "#1 succeeded", null, List.of(), Instant.parse("2026-12-01T10:00:00Z"));

        assertThatIllegalStateException().isThrownBy(() -> this.repository.record(episode))
                .withMessage("The episode of step 'readiness#1' of work 'work-1' could not be written")
                .withCauseInstanceOf(TransactionCanceledException.class);
    }
}
