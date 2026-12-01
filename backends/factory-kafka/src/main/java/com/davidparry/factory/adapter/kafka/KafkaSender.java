package com.davidparry.factory.adapter.kafka;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.jspecify.annotations.Nullable;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

/**
 * Sends text records and waits a bounded time for the broker to take each one, so no send holds up
 * its caller for long. Every Kafka adapter sends through one of these.
 */
public final class KafkaSender implements AutoCloseable {

    private final ProducerFactory<String, String> producers;

    private final KafkaTemplate<String, String> template;

    private final Duration timeout;

    public KafkaSender(ProducerFactory<String, String> producers, Duration timeout) {
        this.producers = Objects.requireNonNull(producers, "producers");
        this.template = new KafkaTemplate<>(producers);
        // The default listener logs a failed record's value, which can be requirement text.
        this.template.setProducerListener(null);
        this.timeout = Objects.requireNonNull(timeout, "timeout");
    }

    /**
     * A sender built on {@code producers}' connection and security settings, sending text and
     * waiting no longer than {@code timeout} for topic metadata or buffer space.
     */
    @SuppressWarnings("unchecked")
    public static KafkaSender from(DefaultKafkaProducerFactory<?, ?> producers, Duration timeout) {
        ProducerFactory<?, ?> text = producers.copyWithConfigurationOverride(Map.of(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.MAX_BLOCK_MS_CONFIG, timeout.toMillis()));
        return new KafkaSender((ProducerFactory<String, String>) text, timeout);
    }

    /** Returns once the broker has the record; throws when it refuses it or the timeout passes. */
    public void send(String topic, @Nullable String key, String body) {
        try {
            this.template.send(topic, key, body).get(this.timeout.toMillis(), TimeUnit.MILLISECONDS);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted sending to Kafka topic " + topic, ex);
        }
        catch (ExecutionException ex) {
            throw new IllegalStateException("Kafka refused a record for topic " + topic, ex.getCause());
        }
        catch (TimeoutException ex) {
            throw new IllegalStateException(
                    "Kafka did not take a record for topic " + topic + " within " + this.timeout, ex);
        }
    }

    @Override
    public void close() {
        this.producers.reset();
    }
}
