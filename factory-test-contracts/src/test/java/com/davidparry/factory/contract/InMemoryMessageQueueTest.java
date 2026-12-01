package com.davidparry.factory.contract;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.davidparry.factory.adapter.messages.MessageQueue;

/** The queue contract against the simplest correct queue, so a failing check is the contract's fault. */
class InMemoryMessageQueueTest extends MessageQueueContract {

    private final Map<String, Queue<String>> queues = new ConcurrentHashMap<>();

    @Override
    protected MessageQueue newQueue(String name) {
        Queue<String> waiting = this.queues.computeIfAbsent(name, key -> new ConcurrentLinkedQueue<>());
        return new MessageQueue() {

            @Override
            public void send(String body) {
                waiting.add(body);
            }

            @Override
            public List<String> receive(int max) {
                List<String> bodies = new ArrayList<>();
                String body;
                while (bodies.size() < max && (body = waiting.poll()) != null) {
                    bodies.add(body);
                }
                return bodies;
            }
        };
    }
}
