package com.davidparry.factory.adapter.kafka;

import java.time.Duration;
import java.util.Map;

import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.events.BoardEventPublisher;
import com.davidparry.factory.contract.BoardEventsContract;
import com.davidparry.factory.contract.ContractNames;

class KafkaBoardEventsIT extends BoardEventsContract {

    private static final String TOPIC = ContractNames.unique("board-events");

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final KafkaBroker.Opened opened = new KafkaBroker.Opened();

    @BeforeAll
    static void createTopic() {
        KafkaBroker.createTopic(TOPIC);
    }

    @Override
    protected BoardEventPublisher newPublisher(MeterRegistry registry) {
        return new KafkaBoardEvents(this.opened.add(KafkaBroker.sender()), TOPIC, CODEC, false, registry, JSON);
    }

    @Override
    protected BoardEventPublisher newUnreachablePublisher(MeterRegistry registry) {
        KafkaSender nowhere = KafkaSender.from(
                new DefaultKafkaProducerFactory<>(Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:1")),
                Duration.ofSeconds(1));
        return new KafkaBoardEvents(this.opened.add(nowhere), TOPIC, CODEC, false, registry, JSON);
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
