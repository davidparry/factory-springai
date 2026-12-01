package com.davidparry.factory.contract;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.messages.MessageQueue;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What every {@link MessageQueue} adapter must do: hand out every sent body once, with its text
 * unchanged, never more bodies than a {@code receive} asks for, and nothing from an empty queue.
 * Each adapter's test extends this class and supplies a queue through {@link #newQueue}. Delivery is
 * at most once: a body handed out by {@code receive} is not handed out again.
 */
public abstract class MessageQueueContract {

    /** How long a test waits for sent bodies to come back. */
    protected static final Duration WAIT = Duration.ofSeconds(20);

    /** A queue of this name, created when missing. Every test passes a fresh name. */
    protected abstract MessageQueue newQueue(String name);

    @Test
    void aSentBodyIsReceivedOnceAndThenGone() {
        MessageQueue queue = newQueue(unique("queue"));
        queue.send("{\"work\":\"work-1\"}");

        assertThat(receive(queue, 1)).containsExactly("{\"work\":\"work-1\"}");
        assertThat(queue.receive(10)).as("a received body is not handed out again").isEmpty();
    }

    @Test
    void everySentBodyArrivesExactlyOnce() {
        MessageQueue queue = newQueue(unique("queue"));
        List<String> sent = IntStream.rangeClosed(1, 5).mapToObj(i -> "{\"work\":\"work-" + i + "\"}").toList();
        sent.forEach(queue::send);

        assertThat(receive(queue, sent.size())).containsExactlyInAnyOrderElementsOf(sent);
    }

    @Test
    void aReceiveHandsOutNoMoreThanAsked() {
        MessageQueue queue = newQueue(unique("queue"));
        List<String> sent = IntStream.rangeClosed(1, 4).mapToObj(i -> "body-" + i).toList();
        sent.forEach(queue::send);

        List<String> received = new ArrayList<>();
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (received.size() < sent.size() && System.nanoTime() < deadline) {
            List<String> batch = queue.receive(2);
            assertThat(batch).hasSizeLessThanOrEqualTo(2);
            received.addAll(batch);
        }
        assertThat(received).containsExactlyInAnyOrderElementsOf(sent);
    }

    @Test
    void aBodyKeepsItsExactText() {
        MessageQueue queue = newQueue(unique("queue"));
        String body = "{\"text\":\"Müssen in € abrechnen.\\nZeile 2\",\"quoted\":\"\\\"EUR\\\"\"}";
        queue.send(body);

        assertThat(receive(queue, 1)).containsExactly(body);
    }

    @Test
    void anEmptyQueueHandsOutNothing() {
        assertThat(newQueue(unique("queue")).receive(10)).isEmpty();
    }

    /** Receives until {@code count} bodies have arrived or {@link #WAIT} has passed. */
    protected static List<String> receive(MessageQueue queue, int count) {
        List<String> received = new ArrayList<>();
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (received.size() < count && System.nanoTime() < deadline) {
            received.addAll(queue.receive(count - received.size()));
        }
        return received;
    }
}
