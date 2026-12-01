package com.davidparry.factory.adapter.messages;

import java.util.List;

/**
 * One queue of text bodies, such as the run intake queue. An adapter sends and receives bodies; it
 * does not decide what a run does next. Each body sent is handed out once, with its exact text,
 * in no guaranteed order.
 */
public interface MessageQueue {

    /** Puts one body on the queue. */
    void send(String body);

    /**
     * Hands out at most {@code max} waiting bodies, or none when nothing arrives while the adapter
     * waits; a body handed out is not handed out again.
     */
    List<String> receive(int max);
}
