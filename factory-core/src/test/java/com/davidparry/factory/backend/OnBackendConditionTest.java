package com.davidparry.factory.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class OnBackendConditionTest {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
        .withUserConfiguration(Beans.class);

    @Test
    void aBeanIsBuiltOnlyForTheBackendItsComponentUses() {
        this.contexts.run(context -> assertThat(context).hasBean("inMemoryBoard")
            .doesNotHaveBean("jdbcBoard")
            .hasBean("processSpend")
            .doesNotHaveBean("sharedSpend"));
        this.contexts.withPropertyValues("factory.memory.backend=jdbc", "factory.spend.backend=dynamodb")
            .run(context -> assertThat(context).hasBean("jdbcBoard")
                .doesNotHaveBean("inMemoryBoard")
                .hasBean("sharedSpend")
                .doesNotHaveBean("processSpend"));
    }

    @Test
    void withoutAComponentAnyComponentUsingTheBackendMatches() {
        this.contexts.run(context -> assertThat(context).doesNotHaveBean("jdbcModule"));
        this.contexts.withPropertyValues("factory.memory.long-term.backend=jdbc")
            .run(context -> assertThat(context).hasBean("jdbcModule").doesNotHaveBean("jdbcBoard"));
    }

    @Test
    void severalComponentsMatchWhenAnyUsesTheBackend() {
        this.contexts.run(context -> assertThat(context).doesNotHaveBean("gcpClient"));
        this.contexts.withPropertyValues("factory.secrets.backend=gcp")
            .run(context -> assertThat(context).hasBean("gcpClient"));
    }

    @Test
    void eventsMatchEveryListedPublisher() {
        this.contexts.withPropertyValues("factory.memory.events.backends=redis,kafka")
            .run(context -> assertThat(context).hasBean("kafkaEvents"));
        this.contexts.withPropertyValues("factory.memory.events.backends=redis")
            .run(context -> assertThat(context).doesNotHaveBean("kafkaEvents"));
    }

    @Test
    void aNegationWithoutAComponentFailsStartup() {
        new ApplicationContextRunner().withUserConfiguration(NegationWithoutComponent.class)
            .run(context -> assertThat(context).hasFailed()
                .getFailure()
                .rootCause()
                .hasMessageContaining("negates a backend without naming a component"));
    }

    @Configuration(proxyBeanMethods = false)
    static class Beans {

        @Bean
        @ConditionalOnBackend(component = BackendComponent.BOARD, value = "memory")
        String inMemoryBoard() {
            return "memory";
        }

        @Bean
        @ConditionalOnBackend(component = BackendComponent.BOARD, value = "jdbc")
        String jdbcBoard() {
            return "jdbc";
        }

        @Bean
        @ConditionalOnBackend(component = BackendComponent.SPEND, value = "memory")
        String processSpend() {
            return "memory";
        }

        @Bean
        @ConditionalOnBackend(component = BackendComponent.SPEND, value = "!memory")
        String sharedSpend() {
            return "shared";
        }

        @Bean
        @ConditionalOnBackend("jdbc")
        String jdbcModule() {
            return "jdbc";
        }

        @Bean
        @ConditionalOnBackend(component = { BackendComponent.MESSAGES, BackendComponent.ARCHIVE,
                BackendComponent.SECRETS }, value = "gcp")
        String gcpClient() {
            return "gcp";
        }

        @Bean
        @ConditionalOnBackend(component = BackendComponent.EVENTS, value = "kafka")
        String kafkaEvents() {
            return "kafka";
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class NegationWithoutComponent {

        @Bean
        @ConditionalOnBackend("!memory")
        String anything() {
            return "anything";
        }
    }
}
