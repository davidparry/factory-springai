package com.davidparry.factory.adapter.kafka;

import java.time.Duration;

import org.apache.kafka.clients.producer.MockProducer;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KafkaSenderTest {

    @Test
    void aSendReturnsOnceTheBrokerHasTheRecord() {
        MockProducer<String, String> producer = producer(true);

        new KafkaSender(() -> producer, Duration.ofSeconds(1)).send("factory-board-events", "work-1", "{}");

        assertThat(producer.history()).singleElement().satisfies(record -> {
            assertThat(record.topic()).isEqualTo("factory-board-events");
            assertThat(record.key()).isEqualTo("work-1");
            assertThat(record.value()).isEqualTo("{}");
        });
    }

    @Test
    void aRecordTheBrokerRefusesFailsTheSend() {
        MockProducer<String, String> producer = producer(false);
        Thread.ofVirtual().start(() -> {
            awaitSent(producer);
            producer.errorNext(new RecordTooLargeException("too large"));
        });

        assertThatThrownBy(() -> new KafkaSender(() -> producer, Duration.ofSeconds(5)).send("factory-runs", null, "{}"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Kafka refused a record for topic factory-runs")
            .cause()
            .hasRootCauseInstanceOf(RecordTooLargeException.class);
    }

    @Test
    void aBrokerThatNeverAnswersFailsTheSendAtTheTimeout() {
        MockProducer<String, String> producer = producer(false);

        assertThatThrownBy(() -> new KafkaSender(() -> producer, Duration.ofMillis(50)).send("factory-runs", null, "{}"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Kafka did not take a record for topic factory-runs within PT0.05S");
    }

    @Test
    void anInterruptedSendFailsAndKeepsTheInterrupt() {
        MockProducer<String, String> producer = producer(false);
        KafkaSender sender = new KafkaSender(() -> producer, Duration.ofSeconds(5));

        Thread.currentThread().interrupt();
        assertThatThrownBy(() -> sender.send("factory-runs", null, "{}")).isInstanceOf(IllegalStateException.class)
            .hasMessage("Interrupted sending to Kafka topic factory-runs");
        assertThat(Thread.interrupted()).isTrue();
    }

    private static MockProducer<String, String> producer(boolean autoComplete) {
        return new MockProducer<>(autoComplete, null, new StringSerializer(), new StringSerializer());
    }

    private static void awaitSent(MockProducer<String, String> producer) {
        while (producer.history().isEmpty()) {
            Thread.onSpinWait();
        }
    }
}
