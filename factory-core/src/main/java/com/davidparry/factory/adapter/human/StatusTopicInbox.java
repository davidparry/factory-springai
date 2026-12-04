package com.davidparry.factory.adapter.human;

import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.run.HumanNotice;

/**
 * The status topic the factory already publishes to: naming this inbox adds the link to the run's
 * waiting notice on Kafka, SNS or Pub/Sub. {@code PassEvents} publishes that notice when the run
 * waits, so sending here has nothing left to do.
 */
final class StatusTopicInbox implements Inbox {

    private final String name;

    StatusTopicInbox(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    @Override
    public String name() {
        return this.name;
    }

    @Override
    public String type() {
        return "status-topic";
    }

    @Override
    public boolean hears(String event) {
        return Set.of("opened").contains(event);
    }

    @Override
    public Attempt send(HumanNotice notice, String delivery) {
        return new Attempt.Sent();
    }
}
