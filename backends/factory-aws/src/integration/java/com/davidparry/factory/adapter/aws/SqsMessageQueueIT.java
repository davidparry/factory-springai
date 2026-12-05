package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.messages.MessageQueue;
import com.davidparry.factory.contract.MessageQueueContract;

import static org.assertj.core.api.Assertions.assertThat;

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

    @Test
    void aSecondProcessFindsTheQueueTheFirstCreated() {
        MessageQueue first = newQueue("factory-runs-shared");
        MessageQueue second = newQueue("factory-runs-shared");

        first.send("run billing");

        assertThat(second.receive(10)).containsExactly("run billing");
    }
}
