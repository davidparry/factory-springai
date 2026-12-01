package com.davidparry.factory.contract;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.llm.SpendStore.Entry;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What every {@link SpendStore} adapter must do: give back the rows added under a key from the
 * moment asked on, leave earlier rows out, and keep keys apart. Each adapter's test extends this
 * class and supplies stores through {@link #newStore}. Every instance shares the rows, so two
 * processes recording at the same moment must both be counted. Moments are kept to the millisecond.
 */
public abstract class SpendStoreContract {

    protected static final Instant NOON = Instant.parse("2026-11-23T12:00:00Z");

    /** A store on the shared backend; each call stands for another process. */
    protected abstract SpendStore newStore();

    @Test
    void anAddedSpendIsReadBackFromItsMoment() {
        SpendStore store = newStore();
        String key = unique("model");

        store.add(key, NOON, 12, 34);

        assertThat(store.since(key, NOON)).containsExactly(new Entry(NOON, 12, 34));
    }

    @Test
    void spendBeforeTheMomentAskedIsLeftOut() {
        SpendStore store = newStore();
        String key = unique("model");
        Instant earlier = NOON.minus(Duration.ofMinutes(1));

        store.add(key, earlier, 5, 6);
        store.add(key, NOON, 7, 8);

        assertThat(store.since(key, NOON)).containsExactly(new Entry(NOON, 7, 8));
        assertThat(store.since(key, earlier)).containsExactlyInAnyOrder(new Entry(earlier, 5, 6), new Entry(NOON, 7, 8));
    }

    @Test
    void keysAreKeptApart() {
        SpendStore store = newStore();
        String model = unique("model");
        String agentOnModel = "design.components|" + model;

        store.add(model, NOON, 10, 20);
        store.add(agentOnModel, NOON, 1, 2);

        assertThat(store.since(model, NOON)).containsExactly(new Entry(NOON, 10, 20));
        assertThat(store.since(agentOnModel, NOON)).containsExactly(new Entry(NOON, 1, 2));
    }

    @Test
    void aKeyNothingWasSpentOnHasNoRows() {
        assertThat(newStore().since(unique("model"), NOON)).isEmpty();
    }

    @Test
    void twoInstancesSpendingAtTheSameMomentAreBothCounted() {
        SpendStore first = newStore();
        SpendStore second = newStore();
        String key = unique("model");

        first.add(key, NOON, 1, 10);
        second.add(key, NOON, 2, 20);
        first.add(key, NOON, 3, 30);

        assertThat(second.since(key, NOON)).containsExactlyInAnyOrder(new Entry(NOON, 1, 10), new Entry(NOON, 2, 20),
                new Entry(NOON, 3, 30));
    }
}
