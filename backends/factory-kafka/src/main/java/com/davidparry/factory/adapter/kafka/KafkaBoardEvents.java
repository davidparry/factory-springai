package com.davidparry.factory.adapter.kafka;

import java.util.Objects;

import io.micrometer.core.instrument.MeterRegistry;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.events.BoardEventCodec;
import com.davidparry.factory.adapter.events.BoardEventPublisher;

/**
 * Board events on one Kafka topic, one for each object a run's steps add to its Embabel blackboard.
 * Each is keyed by its work, so a work's events share a partition and arrive in the order they were
 * sent.
 */
public final class KafkaBoardEvents extends BoardEventPublisher {

    private final KafkaSender sender;

    private final String topic;

    public KafkaBoardEvents(KafkaSender sender, String topic, BoardEventCodec codec, boolean includePayload,
            MeterRegistry registry, JsonMapper json) {
        super("kafka", codec, includePayload, registry, json);
        this.sender = Objects.requireNonNull(sender, "sender");
        this.topic = Objects.requireNonNull(topic, "topic");
    }

    @Override
    protected void send(String key, String body) {
        this.sender.send(this.topic, key, body);
    }
}
