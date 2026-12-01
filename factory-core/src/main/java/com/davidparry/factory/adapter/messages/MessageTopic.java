package com.davidparry.factory.adapter.messages;

/**
 * One topic, such as the run status topic: a subscriber listening when a body is published gets it
 * once, with its exact text, in no guaranteed order. Publishing does not read the topic back.
 */
public interface MessageTopic {

    /** Sends one body to the topic's subscribers. */
    void publish(String body);
}
