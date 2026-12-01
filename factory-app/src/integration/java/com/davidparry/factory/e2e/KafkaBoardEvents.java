package com.davidparry.factory.e2e;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.testcontainers.kafka.KafkaContainer;

import com.davidparry.factory.adapter.events.BoardEvent;
import com.davidparry.factory.adapter.events.BoardEventCodec;
import com.davidparry.factory.contract.ContractNames;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

/** The board events topic as a downstream consumer reads it, from the start, in a group of its own. */
final class KafkaBoardEvents implements AutoCloseable {

    private static final Duration WAIT = Duration.ofSeconds(30);

    private final BoardEventCodec codec = new BoardEventCodec(JsonFixtures.MAPPER);

    private final KafkaConsumer<String, String> consumer;

    private final List<BoardEvent> read = new ArrayList<>();

    KafkaBoardEvents(KafkaContainer kafka, String topic) {
        this.consumer = new KafkaConsumer<>(Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafka.getBootstrapServers(), ConsumerConfig.GROUP_ID_CONFIG, ContractNames.unique("board-events"),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest", ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class, ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class));
        this.consumer.subscribe(List.of(topic));
    }

    /**
     * The work's events once an append has arrived for every one of the sequences, keyed by work
     * as published; the board writes before the event goes out, so events can trail the board.
     */
    List<BoardEvent> awaitAppended(WorkId work, Set<Long> sequences) {
        long deadline = System.nanoTime() + WAIT.toNanos();
        do {
            for (ConsumerRecord<String, String> record : this.consumer.poll(Duration.ofMillis(500))) {
                BoardEvent event = this.codec.decode(record.value());
                if (event.work().equals(work.value())) {
                    if (!work.value().equals(record.key())) {
                        throw new AssertionError("Board event for " + work.value() + " keyed by " + record.key());
                    }
                    this.read.add(event);
                }
            }
            if (appended().containsAll(sequences)) {
                return List.copyOf(this.read);
            }
        }
        while (System.nanoTime() < deadline);
        throw new AssertionError("Board events for %s within %s cover %s of %s".formatted(work.value(), WAIT,
                appended(), sequences));
    }

    private Set<Long> appended() {
        return this.read.stream()
                .filter(event -> event.kind() == BoardEvent.Kind.APPENDED)
                .map(BoardEvent::sequence)
                .collect(Collectors.toSet());
    }

    @Override
    public void close() {
        this.consumer.close();
    }
}
