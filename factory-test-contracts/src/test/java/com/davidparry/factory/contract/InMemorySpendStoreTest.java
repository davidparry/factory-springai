package com.davidparry.factory.contract;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import com.davidparry.factory.adapter.llm.SpendStore;

/** The spend contract against the simplest correct store; every instance shares one set of rows. */
class InMemorySpendStoreTest extends SpendStoreContract {

    private final Map<String, List<SpendStore.Entry>> rows = new ConcurrentHashMap<>();

    @Override
    protected SpendStore newStore() {
        return new SpendStore() {

            @Override
            public void add(String key, Instant at, long tokens, long costMicros) {
                InMemorySpendStoreTest.this.rows.computeIfAbsent(key, ignored -> new CopyOnWriteArrayList<>())
                    .add(new Entry(at, tokens, costMicros));
            }

            @Override
            public List<Entry> since(String key, Instant since) {
                return InMemorySpendStoreTest.this.rows.getOrDefault(key, List.of())
                    .stream()
                    .filter(entry -> !entry.at().isBefore(since))
                    .toList();
            }
        };
    }
}
