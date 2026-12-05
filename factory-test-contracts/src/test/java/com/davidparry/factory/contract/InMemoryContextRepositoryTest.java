package com.davidparry.factory.contract;

import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.domain.memory.ContextRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class InMemoryContextRepositoryTest extends ContextRepositoryContract {

    private static final int WINDOW = 4;

    @Override
    protected ContextRepository newRepository() {
        return new InMemoryContextRepository(WINDOW);
    }

    @Override
    protected OptionalInt window() {
        return OptionalInt.of(WINDOW);
    }

    @Test
    void theWindowHoldsAtLeastOneContext() {
        assertThatIllegalArgumentException().isThrownBy(() -> new InMemoryContextRepository(0))
                .withMessageContaining("at least one context");
    }

    @Test
    void anAdapterThatNamesNoWindowIsHeldToKeepingEveryContext() {
        ContextRepositoryContract keepsEverything = new ContextRepositoryContract() {

            @Override
            protected ContextRepository newRepository() {
                return new InMemoryContextRepository();
            }
        };

        assertThat(keepsEverything.window()).isEmpty();
    }
}
