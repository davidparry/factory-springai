package com.davidparry.factory.adapter.azure;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModules;

import static org.assertj.core.api.Assertions.assertThat;

class AzureModuleTest {

    private final FactoryModules modules = FactoryModules.load(getClass().getClassLoader());

    @Test
    void theModuleIsFoundOnTheClasspath() {
        assertThat(this.modules.names()).contains("azure");
    }

    @Test
    void itServesEveryMemoryPartAsCosmosOnly() {
        for (BackendComponent component : Set.of(BackendComponent.BOARD, BackendComponent.CONTEXT,
                BackendComponent.LONG_TERM, BackendComponent.LOCKS, BackendComponent.EPISODES)) {
            assertThat(this.modules.backends(component)).as(component.name()).contains("cosmos");
        }
        assertThat(this.modules.backends(BackendComponent.SPEND)).doesNotContain("cosmos");
        assertThat(this.modules.backends(BackendComponent.MESSAGES)).doesNotContain("cosmos", "azure");
    }
}
