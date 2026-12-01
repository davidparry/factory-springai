package com.davidparry.factory.backend;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.autoconfigure.AutoConfigurationMetadata;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class BackendAutoConfigurationFilterTest {

    private static final String DATA_SOURCE = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration";

    private static final String FLYWAY = "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration";

    private static final String WEB_MVC = "org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration";

    @TempDir
    Path classpath;

    @Test
    void aPackagedModuleNoComponentUsesBringsNoAutoConfiguration() throws IOException {
        boolean[] matches = filter(new MockEnvironment())
            .match(new String[] { DATA_SOURCE, null, FLYWAY, WEB_MVC }, mock(AutoConfigurationMetadata.class));

        assertThat(matches).containsExactly(false, true, false, true);
    }

    @Test
    void oneComponentUsingTheModuleBringsAllOfIt() throws IOException {
        boolean[] matches = filter(new MockEnvironment().withProperty("factory.memory.locks.backend", "jdbc"))
            .match(new String[] { DATA_SOURCE, FLYWAY, WEB_MVC }, mock(AutoConfigurationMetadata.class));

        assertThat(matches).containsExactly(true, true, true);
    }

    private BackendAutoConfigurationFilter filter(MockEnvironment environment) throws IOException {
        Path services = this.classpath.resolve("META-INF/services/" + FactoryModule.class.getName());
        Files.createDirectories(services.getParent());
        Files.writeString(services, PackagedJdbc.class.getName() + "\n");
        BackendAutoConfigurationFilter filter = new BackendAutoConfigurationFilter();
        filter.setEnvironment(environment);
        filter.setBeanClassLoader(new URLClassLoader(new URL[] { this.classpath.toUri().toURL() }, getClass().getClassLoader()));
        return filter;
    }

    /** What the jdbc module lists, loaded the way the application loads it. */
    public static final class PackagedJdbc implements FactoryModule {

        private final FactoryModule module = new TestModule("jdbc", Map.of(BackendComponent.LOCKS, Set.of("jdbc")),
                TestModule.JDBC.autoConfigurations());

        @Override
        public String name() {
            return this.module.name();
        }

        @Override
        public Set<String> backends(BackendComponent component) {
            return this.module.backends(component);
        }

        @Override
        public Set<String> autoConfigurations() {
            return this.module.autoConfigurations();
        }
    }
}
