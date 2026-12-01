package com.davidparry.factory.adapter.aws;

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

class DynamoContextLocksIT extends ContextLocksContract {

    private final Clock clock = Clock.systemUTC();

    private final FlociAws.Opened opened = new FlociAws.Opened();

    private final List<LeaseContextLocks> locks = new ArrayList<>();

    private DynamoMemoryTables tables;

    @BeforeEach
    void freshTables() {
        this.tables = this.opened.add(FlociAws.freshTables());
    }

    @AfterEach
    void close() throws Exception {
        this.locks.forEach(LeaseContextLocks::close);
        this.opened.closeAll();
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
        new DynamoLeases(this.tables).take(BILLING, "a-holder-that-died", this.clock.instant(), runsOut);
        AtomicBoolean ran = new AtomicBoolean();

        CompletableFuture.runAsync(() -> newLocks().withLock(BILLING, () -> ran.set(true))).get(10, TimeUnit.SECONDS);

        assertThat(ran).isTrue();
        assertThat(this.clock.instant()).as("the lease was waited out").isAfterOrEqualTo(runsOut);
    }

    private LeaseContextLocks open(Duration lease) {
        LeaseContextLocks opened = new LeaseContextLocks(new DynamoLeases(this.tables), this.clock, lease, "dynamodb");
        this.locks.add(opened);
        return opened;
    }
}
