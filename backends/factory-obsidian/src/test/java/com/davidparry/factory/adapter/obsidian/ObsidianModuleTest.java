package com.davidparry.factory.adapter.obsidian;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModules;

import static org.assertj.core.api.Assertions.assertThat;

class ObsidianModuleTest {

    private final FactoryModules modules = FactoryModules.load(getClass().getClassLoader());

    @Test
    void theModuleIsFoundOnTheClasspath() {
        assertThat(this.modules.names()).contains("obsidian");
    }

    @Test
    void itServesLongTermMemoryAndNothingElse() {
        assertThat(this.modules.components("obsidian")).containsExactly(BackendComponent.LONG_TERM);
        for (BackendComponent component : BackendComponent.values()) {
            assertThat(this.modules.provides(component, "obsidian")).as(component.id())
                .isEqualTo(component == BackendComponent.LONG_TERM);
        }
    }

    @Test
    void itHasNoBootAutoConfigurationToLeaveOut() {
        assertThat(new ObsidianModule().autoConfigurations()).isEmpty();
    }
}
