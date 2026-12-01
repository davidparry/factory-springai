package com.davidparry.factory.adapter.kafka;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModules;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaModuleTest {

    private final FactoryModules modules = FactoryModules.load(getClass().getClassLoader());

    @Test
    void theModuleIsFoundOnTheClasspath() {
        assertThat(this.modules.names()).contains("kafka");
    }

    @Test
    void itServesMessagesAndBoardEventsOnly() {
        assertThat(this.modules.backends(BackendComponent.MESSAGES)).contains("kafka");
        assertThat(this.modules.backends(BackendComponent.EVENTS)).contains("kafka");
        assertThat(this.modules.backends(BackendComponent.BOARD)).doesNotContain("kafka");
        assertThat(this.modules.backends(BackendComponent.SPEND)).doesNotContain("kafka");
    }

    @Test
    void bootsKafkaClientsAreLeftOutUntilAComponentUsesKafka() {
        String boot = "org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration";

        assertThat(this.modules.wanted(boot, Set.of("memory", "local"))).isFalse();
        assertThat(this.modules.wanted(boot, Set.of("memory", "kafka"))).isTrue();
    }
}
