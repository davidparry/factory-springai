package com.davidparry.factory.adapter.jdbc;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.ContextLocksContract;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class JdbcContextLocksIT extends ContextLocksContract {

    @Override
    protected ContextLocks newLocks() {
        return JdbcMemoryDatabase.contextLocks();
    }

    @Test
    void theWorkCommitsOrRollsBackAsOne() {
        ContextLocks locks = newLocks();
        ContextRepository contexts = JdbcMemoryDatabase.contextRepository();
        ContextEntry answer = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 0);

        assertThatIllegalStateException().isThrownBy(() -> locks.withLock(BILLING, () -> {
            contexts.addEntries(BILLING, List.of(answer));
            throw new IllegalStateException("failed after the write");
        }));
        assertThat(contexts.findById(BILLING)).as("the write rolled back with the work").isEmpty();

        locks.withLock(BILLING, () -> contexts.addEntries(BILLING, List.of(answer)));
        assertThat(contexts.findById(BILLING)).hasValueSatisfying(
                context -> assertThat(context.entries()).containsExactly(answer));
    }
}
