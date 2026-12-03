package com.davidparry.factory.adapter.llm;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Spend in this process only, kept for the longest window, a month. */
public final class InMemorySpendStore implements SpendStore {

    private final Map<String, Deque<Entry>> entries = new HashMap<>();

    @Override
    public synchronized void add(String key, Instant at, long tokens, long costMicros) {
        Deque<Entry> kept = this.entries.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        kept.addLast(new Entry(at, tokens, costMicros));
        Instant horizon = at.minus(SpendWindow.MONTH.length());
        while (!kept.isEmpty() && kept.peekFirst().at().isBefore(horizon)) {
            kept.removeFirst();
        }
    }

    @Override
    public synchronized List<Entry> since(String key, Instant since) {
        Deque<Entry> kept = this.entries.get(key);
        return kept == null ? List.of() : kept.stream().filter(entry -> !entry.at().isBefore(since)).toList();
    }
}
