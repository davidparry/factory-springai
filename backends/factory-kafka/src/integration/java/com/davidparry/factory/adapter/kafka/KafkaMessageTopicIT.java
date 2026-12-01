package com.davidparry.factory.adapter.kafka;

import java.time.Duration;

import org.junit.jupiter.api.AfterEach;

import com.davidparry.factory.adapter.messages.MessageTopic;
import com.davidparry.factory.contract.MessageTopicContract;

/** Reads the topic the way a notice consumer would: in a consumer group of its own. */
class KafkaMessageTopicIT extends MessageTopicContract {

    private final KafkaBroker.Opened opened = new KafkaBroker.Opened();

    @Override
    protected MessageTopic newTopic(String name) {
        KafkaBroker.createTopic(name);
        return new KafkaMessageTopic(this.opened.add(KafkaBroker.sender()), name);
    }

    @Override
    protected Subscription subscribe(MessageTopic topic, String name) {
        return this.opened.add(new KafkaMessageQueue(this.opened.add(KafkaBroker.sender()), KafkaBroker.consumers(),
                name, name + "-reader", Duration.ofSeconds(1)))::receive;
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
