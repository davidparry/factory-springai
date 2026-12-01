package com.davidparry.factory.adapter.redis;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.davidparry.factory.contract.ContextLocksContract;
import com.davidparry.factory.contract.ContractNames;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

@ExtendWith(OutputCaptureExtension.class)
class RedisContextLocksIT extends ContextLocksContract {

    private final List<RedisContextLocks> opened = new ArrayList<>();

    @Override
    protected ContextLocks newLocks() {
        return open(Duration.ofSeconds(30));
    }

    @AfterEach
    void closeLocks() {
        this.opened.forEach(RedisContextLocks::close);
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
    void aLockLostWhileItsWorkRanIsReportedRatherThanFailingTheWork(CapturedOutput output) {
        RedisContextLocks locks = open(Duration.ofSeconds(30));
        ContextId context = new ContextId(ContractNames.unique("lost"));
        StringRedisTemplate redis = RedisServer.template();

        locks.withLock(context, () -> redis.delete(redis.keys("*" + context.value() + "*")));

        assertThat(output).contains("The lock on context " + context + " was lost before its work finished");
    }

    @Test
    void aLeaseTooShortToRenewIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> open(Duration.ofMillis(2)));
    }

    private RedisContextLocks open(Duration lease) {
        RedisContextLocks locks = new RedisContextLocks(RedisServer.connections(), "factory", lease);
        this.opened.add(locks);
        return locks;
    }
}
