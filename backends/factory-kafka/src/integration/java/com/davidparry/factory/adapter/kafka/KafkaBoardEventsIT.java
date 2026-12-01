package com.davidparry.factory.adapter.kafka;

import java.time.Duration;
import java.util.Map;

import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;

import com.davidparry.factory.contract.BoardEventsContract;
import com.davidparry.factory.contract.ContractNames;
import com.davidparry.factory.domain.memory.MemoryListener;

class KafkaBoardEventsIT extends BoardEventsContract {

    private static final String TOPIC = ContractNames.unique("board-events");

    private final KafkaBroker.Opened opened = new KafkaBroker.Opened();

    @BeforeAll
    static void createTopic() {
        KafkaBroker.createTopic(TOPIC);
    }

    @Override
    protected MemoryListener newPublisher(boolean includePayload, MeterRegistry registry) {
        return new KafkaBoardEvents(this.opened.add(KafkaBroker.sender()), TOPIC, CODEC, includePayload, registry);
    }

    @Override
    protected MemoryListener newUnreachablePublisher(MeterRegistry registry) {
        KafkaSender nowhere = KafkaSender.from(
                new DefaultKafkaProducerFactory<>(Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:1")),
                Duration.ofSeconds(1));
        return new KafkaBoardEvents(this.opened.add(nowhere), TOPIC, CODEC, false, registry);
    }

    @Override
    protected EventReader openReader() {
        KafkaMessageQueue reader = this.opened.add(new KafkaMessageQueue(this.opened.add(KafkaBroker.sender()),
                KafkaBroker.consumers(), TOPIC, ContractNames.unique("reader"), Duration.ofMillis(500)));
        return () -> reader.receive(500);
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
