package com.davidparry.factory.adapter.kafka;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import org.apache.kafka.clients.consumer.CloseOptions;
import org.apache.kafka.clients.consumer.CommitFailedException;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.ConsumerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** What a receive commits, and what it does when a commit fails or a partition moves away. */
class KafkaMessageQueueTest {

    private static final TopicPartition FIRST = new TopicPartition("factory-runs", 0);

    private static final TopicPartition SECOND = new TopicPartition("factory-runs", 1);

    @SuppressWarnings("unchecked")
    private final Consumer<String, String> consumer = mock(Consumer.class);

    @SuppressWarnings("unchecked")
    private final ConsumerFactory<String, String> consumers = mock(ConsumerFactory.class);

    @Test
    void aReceiveCommitsPastWhatItHandsOutAndKeepsTheRestForTheNext() {
        when(this.consumer.poll(any(Duration.class))).thenReturn(records(record(FIRST, 5), record(FIRST, 6),
                record(FIRST, 7)));
        KafkaMessageQueue queue = queue();

        assertThat(queue.receive(2)).containsExactly("0:5", "0:6");
        assertThat(queue.receive(5)).containsExactly("0:7");

        verify(this.consumer).commitSync(Map.of(FIRST, new OffsetAndMetadata(7)));
        verify(this.consumer).commitSync(Map.of(FIRST, new OffsetAndMetadata(8)));
        verify(this.consumer, times(1)).poll(any(Duration.class));
    }

    @Test
    void aFailedCommitHandsOutNothingAndRewindsToTheFirstRecordNotHandedOut() {
        when(this.consumer.poll(any(Duration.class))).thenReturn(records(record(FIRST, 5), record(FIRST, 6),
                record(FIRST, 7), record(SECOND, 3)), ConsumerRecords.empty());
        when(this.consumer.assignment()).thenReturn(Set.of(FIRST, SECOND));
        doThrow(new CommitFailedException()).when(this.consumer).commitSync(any(Map.class));
        KafkaMessageQueue queue = queue();

        assertThat(queue.receive(2)).isEmpty();
        assertThat(queue.receive(2)).as("nothing kept back once rewound").isEmpty();

        verify(this.consumer).seek(FIRST, 5);
        verify(this.consumer).seek(SECOND, 3);
        verify(this.consumer, times(2)).poll(any(Duration.class));
    }

    @Test
    void onlyPartitionsStillOwnedAreRewound() {
        when(this.consumer.poll(any(Duration.class))).thenReturn(records(record(FIRST, 5), record(SECOND, 3)));
        when(this.consumer.assignment()).thenReturn(Set.of(FIRST));
        doThrow(new CommitFailedException()).when(this.consumer).commitSync(any(Map.class));

        assertThat(queue().receive(10)).isEmpty();

        verify(this.consumer).seek(FIRST, 5);
        verify(this.consumer, never()).seek(eq(SECOND), anyLong());
    }

    @Test
    void recordsFromARevokedPartitionAreLeftForItsNewOwner() {
        when(this.consumer.poll(any(Duration.class))).thenReturn(records(record(FIRST, 5), record(SECOND, 3)),
                ConsumerRecords.empty());
        KafkaMessageQueue queue = queue();
        ArgumentCaptor<ConsumerRebalanceListener> listener = ArgumentCaptor.forClass(ConsumerRebalanceListener.class);
        verify(this.consumer).subscribe(eq(List.of("factory-runs")), listener.capture());

        assertThat(queue.receive(1)).containsExactly("0:5");
        listener.getValue().onPartitionsRevoked(List.of(SECOND));
        listener.getValue().onPartitionsAssigned(List.of(FIRST));

        assertThat(queue.receive(10)).isEmpty();
        verify(this.consumer, never()).commitSync(Map.of(SECOND, new OffsetAndMetadata(4)));
    }

    @Test
    void askingForNothingPollsNothing() {
        assertThat(queue().receive(0)).isEmpty();

        verify(this.consumer, never()).poll(any(Duration.class));
    }

    @Test
    void aReceiveWokenForCloseHandsOutNothing() {
        when(this.consumer.poll(any(Duration.class))).thenThrow(new WakeupException());

        assertThat(queue().receive(10)).isEmpty();
    }

    @Test
    void aCommitWokenForCloseHandsOutNothingAndRewindsNothing() {
        when(this.consumer.poll(any(Duration.class))).thenReturn(records(record(FIRST, 5)));
        doThrow(new WakeupException()).when(this.consumer).commitSync(any(Map.class));

        assertThat(queue().receive(10)).isEmpty();

        verify(this.consumer, never()).seek(any(TopicPartition.class), anyLong());
        verify(this.consumer, never()).assignment();
    }

    @Test
    void aClosedQueueHandsOutNothingAndClosesItsConsumerOnce() {
        KafkaMessageQueue queue = queue();

        queue.close();
        queue.close();

        assertThat(queue.receive(10)).isEmpty();
        verify(this.consumer, times(1)).wakeup();
        verify(this.consumer, times(1)).close(any(CloseOptions.class));
        verify(this.consumer, never()).poll(any(Duration.class));
    }

    private KafkaMessageQueue queue() {
        when(this.consumers.createConsumer(eq("factory-intake"), any(), any(), any(Properties.class)))
            .thenReturn(this.consumer);
        return new KafkaMessageQueue(mock(KafkaSender.class), this.consumers, "factory-runs", "factory-intake",
                Duration.ofMillis(10));
    }

    private static ConsumerRecord<String, String> record(TopicPartition partition, long offset) {
        return new ConsumerRecord<>(partition.topic(), partition.partition(), offset, null,
                partition.partition() + ":" + offset);
    }

    @SafeVarargs
    private static ConsumerRecords<String, String> records(ConsumerRecord<String, String>... records) {
        Map<TopicPartition, List<ConsumerRecord<String, String>>> byPartition = new LinkedHashMap<>();
        for (ConsumerRecord<String, String> record : records) {
            byPartition.computeIfAbsent(new TopicPartition(record.topic(), record.partition()),
                    partition -> new ArrayList<>()).add(record);
        }
        return new ConsumerRecords<>(byPartition, Map.of());
    }
}
