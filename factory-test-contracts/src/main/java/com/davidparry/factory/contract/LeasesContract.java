package com.davidparry.factory.contract;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What every store behind {@link LeaseContextLocks} must do with its leases: give a free or run-out
 * lease to whoever takes it, refuse a held one to all but its holder, let only the holder renew or
 * release it, and keep each context's lease apart. Each store's test extends this class and supplies
 * leases through {@link #newLeases}. Times are passed in, so nothing here waits for a lease to run
 * out, and they start at the real time so a store's clean-up of expired leases leaves these alone.
 */
public abstract class LeasesContract {

    protected static final ContextId BILLING = new ContextId("product:billing");

    protected static final ContextId SEARCH = new ContextId("product:search");

    private final Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private LeaseContextLocks.Leases leases;

    /** Leases on a store no other test uses. */
    protected abstract LeaseContextLocks.Leases newLeases();

    @BeforeEach
    void newLeasesPerTest() {
        this.leases = newLeases();
    }

    @Test
    void aFreeLeaseIsTakenAndItsHolderMayTakeItAgain() {
        assertThat(this.leases.take(BILLING, "a", this.now, at(60))).isTrue();
        assertThat(this.leases.take(BILLING, "a", this.now, at(120))).isTrue();
    }

    @Test
    void aHeldLeaseIsRefusedToOthersUntilItRunsOut() {
        this.leases.take(BILLING, "a", this.now, at(60));

        assertThat(this.leases.take(BILLING, "b", at(30), at(90))).isFalse();
        assertThat(this.leases.take(BILLING, "b", at(61), at(121))).as("once it has run out").isTrue();
        assertThat(this.leases.take(BILLING, "a", at(62), at(122))).as("the old holder waits its turn now").isFalse();
    }

    @Test
    void onlyTheHolderRenewsAndARenewalPushesTheExpiryBack() {
        this.leases.take(BILLING, "a", this.now, at(60));

        assertThat(this.leases.renew(BILLING, "b", at(300))).isFalse();
        assertThat(this.leases.renew(BILLING, "a", at(300))).isTrue();
        assertThat(this.leases.take(BILLING, "b", at(120), at(180))).as("the renewed lease still holds").isFalse();
        assertThat(this.leases.renew(SEARCH, "a", at(300))).as("nobody holds that one").isFalse();
    }

    @Test
    void onlyTheHolderReleasesAndAReleasedLeaseIsFree() {
        this.leases.take(BILLING, "a", this.now, at(60));

        this.leases.release(BILLING, "b");
        assertThat(this.leases.take(BILLING, "b", this.now, at(60))).as("another owner's release changes nothing")
                .isFalse();
        this.leases.release(BILLING, "a");
        assertThat(this.leases.take(BILLING, "b", this.now, at(60))).isTrue();
        this.leases.release(SEARCH, "a");
    }

    @Test
    void eachContextHasALeaseOfItsOwn() {
        this.leases.take(BILLING, "a", this.now, at(60));

        assertThat(this.leases.take(SEARCH, "b", this.now, at(60))).isTrue();
    }

    private Instant at(long seconds) {
        return this.now.plusSeconds(seconds);
    }
}
