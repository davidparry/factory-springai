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
    void itServesLongTermMemoryAndEpisodesAndNothingElse() {
        assertThat(this.modules.components("obsidian")).containsExactlyInAnyOrder(BackendComponent.LONG_TERM,
                BackendComponent.EPISODES);
        for (BackendComponent component : BackendComponent.values()) {
            assertThat(this.modules.provides(component, "obsidian")).as(component.id())
                .isEqualTo(component == BackendComponent.LONG_TERM || component == BackendComponent.EPISODES);
        }
    }

    @Test
    void itHasNoBootAutoConfigurationToLeaveOut() {
        assertThat(new ObsidianModule().autoConfigurations()).isEmpty();
    }
}
