package com.davidparry.factory.adapter.gcp;

import com.davidparry.factory.adapter.messages.MessageTopic;
import com.davidparry.factory.contract.MessageTopicContract;

/** Reads the topic the way a notice consumer would: through a subscription to it. */
class PubSubMessageTopicIT extends MessageTopicContract {

    @Override
    protected MessageTopic newTopic(String name) {
        return new PubSubMessageTopic(FlociGcp.http(), FlociGcp.PROJECT, name);
    }

    @Override
    protected Subscription subscribe(MessageTopic topic, String name) {
        return new PubSubMessageQueue(FlociGcp.http(), FlociGcp.PROJECT, name)::receive;
    }
}
