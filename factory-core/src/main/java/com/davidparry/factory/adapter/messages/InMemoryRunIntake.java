package com.davidparry.factory.adapter.messages;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.RunIntake;

/** The local intake: messages stay in this process until something polls them. */
public final class InMemoryRunIntake implements RunIntake {

    private final Deque<IntakeMessage> waiting = new ArrayDeque<>();

    @Override
    public synchronized void send(IntakeMessage message) {
        this.waiting.addLast(message);
    }

    @Override
    public synchronized List<IntakeMessage> poll(int max) {
        List<IntakeMessage> batch = new ArrayList<>();
        while (batch.size() < max && !this.waiting.isEmpty()) {
            batch.add(this.waiting.removeFirst());
        }
        return List.copyOf(batch);
    }
}
