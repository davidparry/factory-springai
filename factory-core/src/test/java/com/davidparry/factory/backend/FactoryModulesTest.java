package com.davidparry.factory.backend;

import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FactoryModulesTest {

    private final FactoryModules modules = FactoryModules.of(TestModule.KAFKA, TestModule.JDBC, new CoreModule());

    @Test
    void coreComesFirstAndIsLeftOutOfTheNames() {
        assertThat(this.modules.all()).extracting(FactoryModule::name).containsExactly("core", "jdbc", "kafka");
        assertThat(this.modules.names()).containsExactly("jdbc", "kafka");
    }

    @Test
    void theClasspathPackagesCore() {
        assertThat(FactoryModules.load(getClass().getClassLoader()).all()).extracting(FactoryModule::name)
            .containsExactly("core");
        assertThat(FactoryModules.load(null).names()).isEmpty();
    }

    @Test
    void eachComponentCollectsTheBackendsEveryModuleProvides() {
        assertThat(this.modules.backends(BackendComponent.BOARD)).containsExactly("memory", "jdbc");
        assertThat(this.modules.backends(BackendComponent.MESSAGES)).containsExactly("local", "kafka");
        assertThat(this.modules.backends(BackendComponent.EVENTS)).containsExactly("kafka");
        assertThat(this.modules.provides(BackendComponent.LONG_TERM, "jdbc")).isTrue();
        assertThat(this.modules.provides(BackendComponent.SPEND, "jdbc")).isFalse();
        assertThat(this.modules.components("kafka")).containsExactly(BackendComponent.EVENTS, BackendComponent.MESSAGES);
        assertThat(this.modules.components("mongodb")).isEmpty();
    }

    @Test
    void anOwnedAutoConfigurationRunsOnlyWhileItsModuleIsUsed() {
        String dataSource = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration";
        String kafka = "org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration";

        assertThat(this.modules.wanted(dataSource, Set.of("memory", "local"))).isFalse();
        assertThat(this.modules.wanted(dataSource, Set.of("jdbc"))).isTrue();
        assertThat(this.modules.wanted(kafka, Set.of("jdbc"))).isFalse();
        assertThat(this.modules.wanted(kafka, Set.of("kafka"))).isTrue();
        assertThat(this.modules.wanted(kafka + "Customizer", Set.of())).isTrue();
        assertThat(this.modules.wanted("org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration",
                Set.of())).isTrue();
    }
}
