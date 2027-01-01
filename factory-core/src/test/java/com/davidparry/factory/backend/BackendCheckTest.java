package com.davidparry.factory.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.core.Ordered;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class BackendCheckTest {

    private static final FactoryModules PACKAGED = FactoryModules.of(new CoreModule(), TestModule.JDBC, TestModule.AWS);

    @Test
    void backendsThePackagedModulesProvidePass() {
        assertThatCode(() -> BackendCheck.verify(selection(), PACKAGED)).doesNotThrowAnyException();
        assertThatCode(() -> BackendCheck.verify(selection("factory.memory.backend", "jdbc", "factory.cloud", "aws",
                "factory.spend.backend", "dynamodb"), PACKAGED)).doesNotThrowAnyException();
    }

    @Test
    void aBackendNoModuleProvidesNamesTheModuleToBuildIn() {
        BackendNotPackagedException failure = failure(selection("factory.memory.backend", "mongodb"), PACKAGED);

        assertThat(failure.description())
            .isEqualTo("factory.memory.backend is 'mongodb' but no packaged module provides it (packaged: aws, jdbc).");
        assertThat(failure.action())
            .isEqualTo("Build factory-app with -Dwith-mongodb, or set factory.memory.backend to memory or jdbc.");
        assertThat(failure).hasMessage(failure.description() + "\n" + failure.action());
    }

    @Test
    void aBackendFromAModuleWithAnotherNameNamesThatModule() {
        BackendNotPackagedException failure = failure(selection("factory.spend.backend", "dynamodb"),
                FactoryModules.of(new CoreModule()));

        assertThat(failure.description())
            .isEqualTo("factory.spend.backend is 'dynamodb' but no packaged module provides it (packaged: none).");
        assertThat(failure.action()).isEqualTo("Build factory-app with -Dwith-aws, or set factory.spend.backend to memory.");
    }

    @Test
    void aBackendPackagedForOtherComponentsSaysWhatItProvides() {
        BackendNotPackagedException failure = failure(selection("factory.memory.backend", "kafka"),
                FactoryModules.of(new CoreModule(), TestModule.JDBC, TestModule.KAFKA));

        assertThat(failure.description()).isEqualTo("factory.memory.backend is 'kafka' but kafka provides no board, "
                + "context, long-term or locks; it provides events and messages.");
        assertThat(failure.action()).isEqualTo("Set factory.memory.backend to memory or jdbc.");
    }

    @Test
    void anUnpackagedPublisherIsNamedInTheEventsList() {
        BackendNotPackagedException failure = failure(selection("factory.memory.events.backends", "kafka"), PACKAGED);

        assertThat(failure.description()).isEqualTo(
                "factory.memory.events.backends lists 'kafka' but no packaged module provides it (packaged: aws, jdbc).");
        assertThat(failure.action())
            .isEqualTo("Build factory-app with -Dwith-kafka, or remove 'kafka' from factory.memory.events.backends.");
    }

    @Test
    void everySettingAtFaultIsReportedOnce() {
        BackendNotPackagedException failure = failure(selection("factory.memory.backend", "redis", "factory.cloud",
                "azure", "factory.archive.backend", "local"), PACKAGED);

        assertThat(failure.description()).isEqualTo("""
                factory.memory.backend is 'redis' but no packaged module provides it (packaged: aws, jdbc).
                factory.cloud is 'azure' but no packaged module provides it (packaged: aws, jdbc).""");
        assertThat(failure.action()).isEqualTo("""
                Build factory-app with -Dwith-redis, or set factory.memory.backend to memory or jdbc.
                Build factory-app with -Dwith-azure, or set factory.cloud to local or aws.""");
    }

    @Test
    void theCheckRunsBeforeEveryOtherPostProcessor() {
        assertThat(new BackendCheck().getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE);
    }

    @Test
    void startupStopsBeforeAnyBeanIsBuilt() {
        new ApplicationContextRunner().withUserConfiguration(Checked.class)
            .withPropertyValues("factory.memory.backend=mongodb")
            .run(context -> {
                assertThat(context).hasFailed();
                assertThat(context.getStartupFailure()).isInstanceOf(BackendNotPackagedException.class)
                    .hasMessageStartingWith("factory.memory.backend is 'mongodb'");
                assertThat(Checked.built).isFalse();
            });
    }

    @Test
    void theFailureAnalysisIsTheSettingAndTheFix() {
        BackendNotPackagedException failure = failure(selection("factory.memory.backend", "mongodb"), PACKAGED);

        FailureAnalysis analysis = new BackendNotPackagedFailureAnalyzer()
            .analyze(new IllegalStateException("context refresh failed", failure));

        assertThat(analysis.getDescription()).isEqualTo(failure.description());
        assertThat(analysis.getAction()).isEqualTo(failure.action());
        assertThat(analysis.getCause()).isSameAs(failure);
    }

    @Test
    void theBeanFactoryCheckReadsTheEnvironmentAndTheClassLoader() {
        BackendCheck check = new BackendCheck();
        MockEnvironment environment = new MockEnvironment();
        environment.setProperty("factory.memory.backend", "memory");
        check.setEnvironment(environment);
        check.setBeanClassLoader(BackendCheckTest.class.getClassLoader());

        assertThatCode(() -> check.postProcessBeanFactory(
                new org.springframework.beans.factory.support.DefaultListableBeanFactory()))
                .doesNotThrowAnyException();
        assertThat(check.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE);
    }

    private static BackendSelection selection(String... properties) {
        MockEnvironment environment = new MockEnvironment();
        for (int i = 0; i < properties.length; i += 2) {
            environment.setProperty(properties[i], properties[i + 1]);
        }
        return BackendSelection.from(environment);
    }

    private static BackendNotPackagedException failure(BackendSelection selection, FactoryModules modules) {
        return catchThrowableOfType(BackendNotPackagedException.class, () -> BackendCheck.verify(selection, modules));
    }

    @Configuration(proxyBeanMethods = false)
    static class Checked {

        static volatile boolean built;

        @Bean
        static BackendCheck backendCheck() {
            return new BackendCheck();
        }

        @Bean
        String someBean() {
            built = true;
            return "built";
        }
    }
}
