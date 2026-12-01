package com.davidparry.factory.adapter.gcp;

import com.davidparry.factory.adapter.messages.MessageQueue;
import com.davidparry.factory.contract.MessageQueueContract;

class PubSubMessageQueueIT extends MessageQueueContract {

    @Override
    protected MessageQueue newQueue(String name) {
        return new PubSubMessageQueue(FlociGcp.http(), FlociGcp.PROJECT, name);
    }
}
