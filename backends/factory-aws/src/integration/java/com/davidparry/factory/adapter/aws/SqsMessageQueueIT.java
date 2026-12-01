package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterEach;

import com.davidparry.factory.adapter.messages.MessageQueue;
import com.davidparry.factory.contract.MessageQueueContract;

class SqsMessageQueueIT extends MessageQueueContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected MessageQueue newQueue(String name) {
        return this.opened.add(new SqsMessageQueue(FlociAws.endpoint(), name));
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
