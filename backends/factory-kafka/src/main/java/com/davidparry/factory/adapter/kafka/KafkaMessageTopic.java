package com.davidparry.factory.adapter.kafka;

import java.util.Objects;

import com.davidparry.factory.adapter.messages.MessageTopic;

/**
 * Run notices on one Kafka topic. Each publish sends one record without a key through
 * {@link KafkaSender} and returns once the broker has it.
 */
public final class KafkaMessageTopic implements MessageTopic {

    private final KafkaSender sender;

    private final String topic;

    public KafkaMessageTopic(KafkaSender sender, String topic) {
        this.sender = Objects.requireNonNull(sender, "sender");
        this.topic = Objects.requireNonNull(topic, "topic");
    }

    @Override
    public void publish(String body) {
        this.sender.send(this.topic, null, body);
    }
}
