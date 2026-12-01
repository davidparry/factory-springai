package com.davidparry.factory.adapter.kafka;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

import org.apache.kafka.clients.consumer.CloseOptions;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.ConsumerFactory;

import com.davidparry.factory.adapter.messages.MessageQueue;

/**
 * Run intake over one Kafka topic. Every instance joins one consumer group, so each record goes to
 * one of them, and a receive commits what it hands out before returning it. A record is therefore
 * handed out at most once, as the SQS queue does by deleting what it receives. A Kafka consumer is
 * not thread-safe, so one thread at a time uses it.
 */
public final class KafkaMessageQueue implements MessageQueue, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(KafkaMessageQueue.class);

    /** Kafka's default waits 30s, which a member closing mid-rebalance can spend in full. */
    private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(5);

    private final KafkaSender sender;

    private final String topic;

    private final Duration pollTimeout;

    private final Consumer<String, String> consumer;

    private final Deque<ConsumerRecord<String, String>> polled = new ArrayDeque<>();

    private final ReentrantLock lock = new ReentrantLock();

    private volatile boolean closed;

    public KafkaMessageQueue(KafkaSender sender, ConsumerFactory<?, ?> consumers, String topic, String group,
            Duration pollTimeout) {
        this.sender = Objects.requireNonNull(sender, "sender");
        this.topic = Objects.requireNonNull(topic, "topic");
        this.pollTimeout = Objects.requireNonNull(pollTimeout, "pollTimeout");
        this.consumer = textConsumer(consumers, Objects.requireNonNull(group, "group"));
        this.consumer.subscribe(List.of(topic), new DropRevoked());
    }

    @Override
    public void send(String body) {
        this.sender.send(this.topic, null, body);
    }

    @Override
    public List<String> receive(int max) {
        if (max < 1) {
            return List.of();
        }
        this.lock.lock();
        try {
            if (this.closed) {
                return List.of();
            }
            if (this.polled.isEmpty()) {
                this.consumer.poll(this.pollTimeout).forEach(this.polled::add);
            }
            List<ConsumerRecord<String, String>> taken = new ArrayList<>();
            while (taken.size() < max && !this.polled.isEmpty()) {
                taken.add(this.polled.removeFirst());
            }
            if (taken.isEmpty()) {
                return List.of();
            }
            return commit(taken);
        }
        catch (WakeupException closing) {
            return List.of();
        }
        finally {
            this.lock.unlock();
        }
    }

    @Override
    public void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        this.consumer.wakeup();
        this.lock.lock();
        try {
            this.consumer.close(CloseOptions.timeout(CLOSE_TIMEOUT));
        }
        finally {
            this.lock.unlock();
        }
    }

    /**
     * Commits past {@code taken} and hands them out. When the commit fails none are handed out: they
     * stay uncommitted, and this consumer rewinds to them so nothing after them is committed first.
     */
    private List<String> commit(List<ConsumerRecord<String, String>> taken) {
        Map<TopicPartition, OffsetAndMetadata> offsets = new HashMap<>();
        taken.forEach(record -> offsets.put(partition(record), new OffsetAndMetadata(record.offset() + 1)));
        try {
            this.consumer.commitSync(offsets);
        }
        catch (WakeupException closing) {
            throw closing;
        }
        catch (KafkaException ex) {
            rewind(taken);
            log.warn("Handed out none of {} intake records on {}: the commit failed ({})", taken.size(), this.topic,
                    ex.toString());
            return List.of();
        }
        return taken.stream().map(ConsumerRecord::value).toList();
    }

    /** Moves back to the first record not handed out on each partition this consumer still owns. */
    private void rewind(List<ConsumerRecord<String, String>> taken) {
        Map<TopicPartition, Long> first = new HashMap<>();
        taken.forEach(record -> first.merge(partition(record), record.offset(), Math::min));
        this.polled.forEach(record -> first.merge(partition(record), record.offset(), Math::min));
        this.polled.clear();
        Set<TopicPartition> owned = this.consumer.assignment();
        first.forEach((partition, offset) -> {
            if (owned.contains(partition)) {
                this.consumer.seek(partition, offset);
            }
        });
    }

    private static TopicPartition partition(ConsumerRecord<?, ?> record) {
        return new TopicPartition(record.topic(), record.partition());
    }

    @SuppressWarnings("unchecked")
    private static Consumer<String, String> textConsumer(ConsumerFactory<?, ?> consumers, String group) {
        Properties overrides = new Properties();
        overrides.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        overrides.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        overrides.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        overrides.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        return (Consumer<String, String>) consumers.createConsumer(group, null, null, overrides);
    }

    /** Records polled from a partition this instance no longer owns are the new owner's to hand out. */
    private final class DropRevoked implements ConsumerRebalanceListener {

        @Override
        public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
            KafkaMessageQueue.this.polled.removeIf(record -> partitions.contains(partition(record)));
        }

        @Override
        public void onPartitionsAssigned(Collection<TopicPartition> partitions) {
        }
    }
}
