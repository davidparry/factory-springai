package com.davidparry.factory.adapter.kafka;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.kafka}: the consumer group intake joins, the topic board events go to, and how
 * long a send or a receive waits. The brokers, security and client settings are Spring Boot's own
 * {@code spring.kafka.*}; the intake and notice topic names are {@code factory.messages.queue} and
 * {@code factory.messages.topic}.
 */
@ConfigurationProperties("factory.kafka")
public class KafkaBackendProperties {

    /** The consumer group every instance joins, so each intake record goes to one of them. */
    private String group = "factory-intake";

    /** Where board events are published, keyed by work. */
    private String eventsTopic = "factory-board-events";

    /**
     * How long a send waits for topic metadata or buffer space, and then again for the broker to
     * take the record.
     */
    private Duration sendTimeout = Duration.ofSeconds(2);

    /** The longest one intake receive waits for records. */
    private Duration pollTimeout = Duration.ofSeconds(1);

    public String getGroup() {
        return this.group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getEventsTopic() {
        return this.eventsTopic;
    }

    public void setEventsTopic(String eventsTopic) {
        this.eventsTopic = eventsTopic;
    }

    public Duration getSendTimeout() {
        return this.sendTimeout;
    }

    public void setSendTimeout(Duration sendTimeout) {
        this.sendTimeout = sendTimeout;
    }

    public Duration getPollTimeout() {
        return this.pollTimeout;
    }

    public void setPollTimeout(Duration pollTimeout) {
        this.pollTimeout = pollTimeout;
    }
}
