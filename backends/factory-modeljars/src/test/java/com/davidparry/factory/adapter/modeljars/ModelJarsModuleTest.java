package com.davidparry.factory.adapter.modeljars;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModules;

import static org.assertj.core.api.Assertions.assertThat;

class ModelJarsModuleTest {

    private final FactoryModules modules = FactoryModules.load(getClass().getClassLoader());

    @Test
    void theModuleIsFoundOnTheClasspath() {
        assertThat(this.modules.names()).contains("modeljars");
    }

    @Test
    void besidesBeingAModelProviderItServesTheScreenAndNothingElse() {
        assertThat(this.modules.components("modeljars")).containsExactly(BackendComponent.SCREEN);
        for (BackendComponent component : BackendComponent.values()) {
            assertThat(this.modules.provides(component, "modeljars")).as(component.id())
                    .isEqualTo(component == BackendComponent.SCREEN);
        }
    }

    @Test
    void itHasNoBootAutoConfigurationToLeaveOut() {
        assertThat(new ModelJarsModule().autoConfigurations()).isEmpty();
    }

    @Test
    void itIsTheModuleTheProviderAsksToBePackaged() {
        assertThat(ModelProvider.MODELJARS.module()).contains(new ModelJarsModule().name());
    }
}
