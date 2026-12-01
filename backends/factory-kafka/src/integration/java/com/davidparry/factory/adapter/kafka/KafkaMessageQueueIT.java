package com.davidparry.factory.adapter.kafka;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.messages.MessageQueue;
import com.davidparry.factory.contract.MessageQueueContract;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

class KafkaMessageQueueIT extends MessageQueueContract {

    private final KafkaBroker.Opened opened = new KafkaBroker.Opened();

    @Override
    protected MessageQueue newQueue(String name) {
        KafkaBroker.createTopic(name);
        return queue(name, name + "-group");
    }

    @Test
    void instancesInOneGroupNeverHandOutTheSameRecord() {
        String name = unique("queue");
        MessageQueue first = newQueue(name);
        MessageQueue second = queue(name, name + "-group");
        List<String> sent = IntStream.rangeClosed(1, 12).mapToObj(i -> "body-" + i).toList();
        sent.forEach(first::send);

        List<String> received = new ArrayList<>();
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (received.size() < sent.size() && System.nanoTime() < deadline) {
            received.addAll(first.receive(5));
            received.addAll(second.receive(5));
        }

        assertThat(received).containsExactlyInAnyOrderElementsOf(sent);
    }

    @Test
    void aRestartedInstanceGetsWhatWasNotHandedOutAndNothingThatWas() throws Exception {
        String name = unique("queue");
        KafkaMessageQueue before = (KafkaMessageQueue) newQueue(name);
        List<String> sent = List.of("body-1", "body-2", "body-3");
        sent.forEach(before::send);
        List<String> handedOut = receive(before, 1);
        before.close();

        List<String> afterRestart = receive(queue(name, name + "-group"), sent.size() - handedOut.size());

        List<String> all = new ArrayList<>(handedOut);
        all.addAll(afterRestart);
        assertThat(handedOut).hasSize(1);
        assertThat(afterRestart).doesNotContainAnyElementsOf(handedOut);
        assertThat(all).containsExactlyInAnyOrderElementsOf(sent);
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }

    private KafkaMessageQueue queue(String topic, String group) {
        KafkaSender sender = this.opened.add(KafkaBroker.sender());
        return this.opened.add(new KafkaMessageQueue(sender, KafkaBroker.consumers(), topic, group,
                Duration.ofSeconds(1)));
    }
}
