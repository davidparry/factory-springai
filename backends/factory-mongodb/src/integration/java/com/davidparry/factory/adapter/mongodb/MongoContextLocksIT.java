package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.contract.ContextLocksContract;
import com.davidparry.factory.domain.memory.ContextLocks;

import static org.assertj.core.api.Assertions.assertThat;

class MongoContextLocksIT extends ContextLocksContract {

    private final Clock clock = Clock.systemUTC();

    private final List<LeaseContextLocks> opened = new ArrayList<>();

    @BeforeEach
    void noLeases() {
        MongoServer.collections().collection(MongoMemoryCollections.CONTEXT_LOCKS).deleteMany(new Document());
    }

    @AfterEach
    void closeLocks() {
        this.opened.forEach(LeaseContextLocks::close);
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
        new MongoLeases(MongoServer.collections()).take(BILLING, "a-holder-that-died", this.clock.instant(), runsOut);
        AtomicBoolean ran = new AtomicBoolean();

        CompletableFuture.runAsync(() -> newLocks().withLock(BILLING, () -> ran.set(true))).get(10, TimeUnit.SECONDS);

        assertThat(ran).isTrue();
        assertThat(this.clock.instant()).as("the lease was waited out").isAfterOrEqualTo(runsOut);
    }

    private LeaseContextLocks open(Duration lease) {
        LeaseContextLocks locks = new LeaseContextLocks(new MongoLeases(MongoServer.collections()), this.clock, lease,
                "mongodb");
        this.opened.add(locks);
        return locks;
    }
}
