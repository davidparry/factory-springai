package com.davidparry.factory.contract;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** What a backend hands out over time, collected until enough has arrived or the wait is over. */
final class Arrivals {

    private Arrivals() {
    }

    /**
     * Asks {@code next} for as many as are still missing until {@code count} have arrived or
     * {@code wait} has passed, and returns what arrived, which falls short of {@code count} only
     * when the wait ran out.
     */
    static <T> List<T> collect(int count, Duration wait, IntFunction<List<T>> next) {
        List<T> arrived = new ArrayList<>();
        long deadline = System.nanoTime() + wait.toNanos();
        while (arrived.size() < count && System.nanoTime() < deadline) {
            arrived.addAll(next.apply(count - arrived.size()));
        }
        return arrived;
    }
}
