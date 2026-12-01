package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * How one notice reached, or failed to reach, one inbox, appended to the link's index work rather
 * than the run's board so a slow send never moves the board under a running pass. It names the
 * inbox, never its address.
 *
 * @param inbox the inbox's name in {@code factory.hitl.inboxes}
 * @param type the inbox's type, such as {@code slack}
 * @param event {@code opened} or {@code decided}
 * @param outcome {@code delivered} or {@code failed}
 * @param attempts sends made, retries included
 * @param error a code for the last failure, such as {@code http-429} or {@code smtp-535}; empty when
 *        delivered
 */
public record HumanDelivery(String inbox, String type, String event, String outcome, int attempts, String error,
        long atMillis) {

    public HumanDelivery {
        Objects.requireNonNull(inbox, "inbox");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(outcome, "outcome");
        error = error == null ? "" : error;
    }
}
