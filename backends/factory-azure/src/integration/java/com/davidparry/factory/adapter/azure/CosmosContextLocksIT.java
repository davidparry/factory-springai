package com.davidparry.factory.adapter.azure;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.contract.ContextLocksContract;
import com.davidparry.factory.domain.memory.ContextLocks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CosmosContextLocksIT extends ContextLocksContract {

    private final Clock clock = Clock.systemUTC();

    private final List<LeaseContextLocks> locks = new ArrayList<>();

    private CosmosMemoryContainers containers;

    @BeforeEach
    void freshContainers() {
        this.containers = FlociAzure.freshContainers();
    }

    @AfterEach
    void close() {
        this.locks.forEach(LeaseContextLocks::close);
    }

    @Override
    protected ContextLocks newLocks() {
        return open(Duration.ofSeconds(30));
    }

    @Test
    void twoInstancesTakeTurnsOnAContext() throws Exception {
        waitsForTheHolder(open(Duration.ofSeconds(30)), open(Duration.ofSeconds(30)), Duration.ofMillis(300));
    }

    @Test
    void aHolderKeepsItsTurnWhileItWorksPastTheLease() throws Exception {
        waitsForTheHolder(open(Duration.ofMillis(300)), open(Duration.ofMillis(300)), Duration.ofMillis(1200));
    }

    @Test
    void aLeaseWhoseHolderDiedIsTakenOnceItRunsOut() throws Exception {
        Instant runsOut = this.clock.instant().plusMillis(400);
        new CosmosLeases(this.containers, this.clock).take(BILLING, "a-holder-that-died", this.clock.instant(), runsOut);
        AtomicBoolean ran = new AtomicBoolean();

        CompletableFuture.runAsync(() -> newLocks().withLock(BILLING, () -> ran.set(true))).get(10, TimeUnit.SECONDS);

        assertThat(ran).isTrue();
        assertThat(this.clock.instant()).as("the lease was waited out").isAfterOrEqualTo(runsOut);
    }

    @Test
    void locksWhoseDatabaseIsGoneFailInsteadOfWaitingForever() {
        LeaseContextLocks gone = new LeaseContextLocks(new CosmosLeases(FlociAzure.missingContainers(), this.clock),
                this.clock, Duration.ofSeconds(30), "cosmos");
        this.locks.add(gone);

        assertThatIllegalStateException().isThrownBy(() -> gone.withLock(BILLING, () -> { }))
                .withMessageContaining(BILLING.value());
    }

    private LeaseContextLocks open(Duration lease) {
        LeaseContextLocks opened = new LeaseContextLocks(new CosmosLeases(this.containers, this.clock), this.clock,
                lease, "cosmos");
        this.locks.add(opened);
        return opened;
    }
}
