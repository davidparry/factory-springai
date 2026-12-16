package com.davidparry.factory.domain.run;

import java.util.List;

/**
 * Tells people about a request through the inboxes its rule names. Sending never slows or fails the
 * run: an adapter sends off the caller's thread and records each delivery on the link's index work.
 */
public interface HumanNotifier {

    /** A request opened, or its link was issued again: send the link to the request's inboxes. */
    void opened(HumanNotice notice);

    /** A person decided: tell the inboxes that asked to hear about decisions. */
    void decided(HumanNotice notice);

    /**
     * Whether one of {@code inboxes} is the status topic, which carries the link on the run's status
     * notice; an empty list stands for the default inboxes.
     */
    boolean onStatusTopic(List<String> inboxes);

    /**
     * The inboxes a notice to {@code inboxes} reaches, by name, each of which is issued a link of its
     * own: the named ones that exist, or the default inboxes when the list is empty. A notifier that
     * names none gets a single link, sent to {@code inboxes} as they are.
     */
    default List<String> recipients(List<String> inboxes) {
        return List.of();
    }

    /** A notifier that tells nobody. */
    static HumanNotifier none() {
        return new HumanNotifier() {
            @Override
            public void opened(HumanNotice notice) {
            }

            @Override
            public void decided(HumanNotice notice) {
            }

            @Override
            public boolean onStatusTopic(List<String> inboxes) {
                return false;
            }
        };
    }
}
