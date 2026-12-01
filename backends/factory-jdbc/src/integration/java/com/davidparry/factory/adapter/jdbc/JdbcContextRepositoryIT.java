package com.davidparry.factory.adapter.jdbc;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.ContextRepositoryContract;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;

import static org.assertj.core.api.Assertions.assertThat;

class JdbcContextRepositoryIT extends ContextRepositoryContract {

    @Override
    protected ContextRepository newRepository() {
        return JdbcMemoryDatabase.contextRepository();
    }

    @Test
    void everySavedEntryIsKept() {
        ContextRepository repository = newRepository();
        MemoryContext context = repository.createWithId(BILLING);
        for (int i = 0; i < 50; i++) {
            context.add(answer("Q: q" + i + "? A: " + i));
        }
        repository.save(context);

        assertThat(repository.findById(BILLING).orElseThrow().entries()).hasSize(50);
    }
}
