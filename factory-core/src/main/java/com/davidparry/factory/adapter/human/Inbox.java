package com.davidparry.factory.adapter.human;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.run.HumanNotice;

/**
 * One named place a notice about a request goes: a Slack channel, a Teams chat, a mailbox, a
 * webhook, the status topic, or this process's memory.
 */
public interface Inbox {

    /** The events an inbox hears when its configuration names none. */
    Set<String> DEFAULT_EVENTS = Set.of("opened");

    /** The name packs and {@code factory.hitl.default-inboxes} refer to it by. */
    String name();

    /** {@code slack}, {@code teams}, {@code email}, {@code webhook}, {@code status-topic} or {@code memory}. */
    String type();

    /** Whether it is told about {@code event}: {@code opened} or {@code decided}. */
    boolean hears(String event);

    /**
     * Sends {@code notice} once.
     *
     * @param delivery the same id on every attempt of one delivery
     */
    Attempt send(HumanNotice notice, String delivery);

    /** The least time between two sends to it, which keeps it under its service's rate. */
    default Duration interval() {
        return Duration.ZERO;
    }

    /** How one attempt went. */
    sealed interface Attempt {

        record Sent() implements Attempt {
        }

        /**
         * Worth trying again.
         *
         * @param error a short code such as {@code http-503}, which goes on the notice meter
         * @param after how long the service asked to wait, or {@code null}
         */
        record Retry(String error, Duration after) implements Attempt {

            public Retry {
                Objects.requireNonNull(error, "error");
            }
        }

        /** Not worth trying again, such as an unknown channel or a refused credential. */
        record Permanent(String error) implements Attempt {

            public Permanent {
                Objects.requireNonNull(error, "error");
            }
        }
    }
}
