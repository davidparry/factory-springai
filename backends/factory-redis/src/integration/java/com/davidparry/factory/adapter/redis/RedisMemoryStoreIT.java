package com.davidparry.factory.adapter.redis;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.MemoryStoreContract;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;

import static org.assertj.core.api.Assertions.assertThat;

class RedisMemoryStoreIT extends MemoryStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        RedisServer.flush();
        return new RedisMemoryStore(RedisServer.template(), "factory", clock);
    }

    @Test
    void aBoardKeepsItsKeysUnderThePrefixAndTheWorksHashTag() {
        MemoryStore store = new RedisMemoryStore(RedisServer.template(), "tenant-a", Clock.fixed(NOW, ZoneOffset.UTC));

        long head = store.append(WORK, 0, READINESS, List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q? A"))).getLast()
                .sequence();
        store.hide(WORK, head, head);

        assertThat(RedisServer.template().keys("tenant-a:*")).containsExactlyInAnyOrder("tenant-a:board:{work-1}:head",
                "tenant-a:board:{work-1}:entries", "tenant-a:board:{work-1}:hidden");
    }
}
