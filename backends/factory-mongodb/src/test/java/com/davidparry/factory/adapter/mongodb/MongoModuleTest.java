package com.davidparry.factory.adapter.mongodb;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModules;

import static org.assertj.core.api.Assertions.assertThat;

class MongoModuleTest {

    private final FactoryModules modules = FactoryModules.load(getClass().getClassLoader());

    @Test
    void theModuleIsFoundOnTheClasspath() {
        assertThat(this.modules.names()).contains("mongodb");
    }

    @Test
    void itServesEveryMemoryPartOnly() {
        for (BackendComponent component : Set.of(BackendComponent.BOARD, BackendComponent.CONTEXT,
                BackendComponent.LONG_TERM, BackendComponent.LOCKS, BackendComponent.EPISODES)) {
            assertThat(this.modules.backends(component)).as(component.name()).contains("mongodb");
        }
        assertThat(this.modules.backends(BackendComponent.SPEND)).doesNotContain("mongodb");
        assertThat(this.modules.backends(BackendComponent.MESSAGES)).doesNotContain("mongodb");
    }

    @Test
    void bootsMongoClientAndSpringDataAreLeftOutUntilAComponentUsesMongo() {
        String client = "org.springframework.boot.mongodb.autoconfigure.MongoAutoConfiguration";
        String data = "org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration";
        assertThat(this.modules.wanted(client, Set.of("memory", "local"))).isFalse();
        assertThat(this.modules.wanted(data, Set.of("memory", "local"))).isFalse();
        assertThat(this.modules.wanted(client, Set.of("memory", "mongodb"))).isTrue();
        assertThat(this.modules.wanted(data, Set.of("memory", "mongodb"))).isTrue();
    }
}
