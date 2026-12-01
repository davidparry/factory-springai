package com.davidparry.factory.contract;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;

import com.davidparry.factory.adapter.messages.MessageTopic;

/** The topic contract against the simplest correct topic, so a failing check is the contract's fault. */
class InMemoryMessageTopicTest extends MessageTopicContract {

    private final Map<String, List<Queue<String>>> subscribers = new ConcurrentHashMap<>();

    @Override
    protected MessageTopic newTopic(String name) {
        List<Queue<String>> readers = this.subscribers.computeIfAbsent(name, key -> new CopyOnWriteArrayList<>());
        return body -> readers.forEach(reader -> reader.add(body));
    }

    @Override
    protected Subscription subscribe(MessageTopic topic, String name) {
        Queue<String> reader = new ConcurrentLinkedQueue<>();
        this.subscribers.get(name).add(reader);
        return max -> {
            List<String> bodies = new ArrayList<>();
            String body;
            while (bodies.size() < max && (body = reader.poll()) != null) {
                bodies.add(body);
            }
            return bodies;
        };
    }
}
