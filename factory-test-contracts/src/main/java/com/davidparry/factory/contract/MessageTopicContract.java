package com.davidparry.factory.contract;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.messages.MessageTopic;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What every {@link MessageTopic} adapter must do: deliver every body published after a subscriber
 * started reading to that subscriber once, with its text unchanged. Each adapter's test extends this
 * class and supplies a topic through {@link #newTopic} and a reader of it through {@link #subscribe}.
 */
public abstract class MessageTopicContract {

    /** How long a test waits for published bodies to reach the subscriber. */
    protected static final Duration WAIT = Duration.ofSeconds(20);

    /** A topic of this name, created when missing. Every test passes a fresh name. */
    protected abstract MessageTopic newTopic(String name);

    /** Starts reading {@code topic} the way a consumer of run notices would. */
    protected abstract Subscription subscribe(MessageTopic topic, String name);

    /** A reader of one topic; only bodies published after it was opened need to arrive. */
    public interface Subscription {

        /** At most {@code max} bodies that arrived since the last call, or none. */
        List<String> receive(int max);
    }

    @Test
    void aPublishedBodyReachesASubscriber() {
        String name = unique("topic");
        MessageTopic topic = newTopic(name);
        Subscription subscription = subscribe(topic, name);

        topic.publish("{\"work\":\"work-1\",\"status\":\"WAITING\"}");

        assertThat(receive(subscription, 1)).containsExactly("{\"work\":\"work-1\",\"status\":\"WAITING\"}");
    }

    @Test
    void everyPublishedBodyArrivesOnce() {
        String name = unique("topic");
        MessageTopic topic = newTopic(name);
        Subscription subscription = subscribe(topic, name);
        List<String> published = List.of("notice-1", "notice-2", "notice-3");

        published.forEach(topic::publish);

        assertThat(receive(subscription, published.size())).containsExactlyInAnyOrderElementsOf(published);
    }

    @Test
    void aBodyKeepsItsExactText() {
        String name = unique("topic");
        MessageTopic topic = newTopic(name);
        Subscription subscription = subscribe(topic, name);
        String body = "{\"reason\":\"Müssen in € abrechnen.\\nZeile 2\"}";

        topic.publish(body);

        assertThat(receive(subscription, 1)).containsExactly(body);
    }

    private static List<String> receive(Subscription subscription, int count) {
        List<String> received = new ArrayList<>();
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (received.size() < count && System.nanoTime() < deadline) {
            received.addAll(subscription.receive(count - received.size()));
        }
        return received;
    }
}
