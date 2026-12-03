package com.davidparry.factory.contract;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import io.micrometer.core.instrument.MeterRegistry;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.events.BoardEventPublisher;

/** The board-events contract against a publisher that keeps what it sends in memory. */
class InMemoryBoardEventsTest extends BoardEventsContract {

    private final List<Queue<String>> readers = new ArrayList<>();

    @Override
    protected BoardEventPublisher newPublisher(MeterRegistry registry) {
        return new BoardEventPublisher("memory", CODEC, false, registry, JsonMapper.builder().build()) {

            @Override
            protected void send(String key, String body) {
                InMemoryBoardEventsTest.this.readers.forEach(reader -> reader.add(body));
            }
        };
    }

    @Override
    protected BoardEventPublisher newUnreachablePublisher(MeterRegistry registry) {
        return new BoardEventPublisher("memory", CODEC, false, registry, JsonMapper.builder().build()) {

            @Override
            protected void send(String key, String body) {
                throw new IllegalStateException("no broker at localhost:1");
            }
        };
    }

    @Override
    protected EventReader openReader() {
        Queue<String> reader = new ConcurrentLinkedQueue<>();
        this.readers.add(reader);
        return () -> {
            List<String> bodies = new ArrayList<>();
            String body;
            while ((body = reader.poll()) != null) {
                bodies.add(body);
            }
            return bodies;
        };
    }
}
