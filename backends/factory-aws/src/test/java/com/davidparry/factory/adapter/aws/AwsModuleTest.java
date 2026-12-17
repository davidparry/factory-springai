package com.davidparry.factory.adapter.aws;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModules;

import static org.assertj.core.api.Assertions.assertThat;

class AwsModuleTest {

    private final FactoryModules modules = FactoryModules.load(getClass().getClassLoader());

    @Test
    void theModuleIsFoundOnTheClasspath() {
        assertThat(this.modules.names()).contains("aws");
    }

    @Test
    void dynamodbServesEveryMemoryPartAndSpend() {
        for (BackendComponent component : Set.of(BackendComponent.BOARD, BackendComponent.CONTEXT,
                BackendComponent.LONG_TERM, BackendComponent.LOCKS, BackendComponent.SPEND, BackendComponent.EPISODES)) {
            assertThat(this.modules.backends(component)).as(component.name()).contains("dynamodb");
        }
        assertThat(this.modules.backends(BackendComponent.MESSAGES)).contains("aws").doesNotContain("dynamodb");
        assertThat(this.modules.backends(BackendComponent.EVENTS)).doesNotContain("aws", "dynamodb");
    }
}
