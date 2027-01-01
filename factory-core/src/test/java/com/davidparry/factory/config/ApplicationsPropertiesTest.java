package com.davidparry.factory.config;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationsPropertiesTest {

    @Test
    void emptyRootsAndTheShippedTimeoutsAreTheDefaults() {
        ApplicationsProperties defaults = new ApplicationsProperties();

        assertThat(defaults.getRoots()).isEmpty();
        assertThat(defaults.rootPaths()).isEmpty();
        assertThat(defaults.getCloneTimeout()).isEqualTo(Duration.ofSeconds(60));
        assertThat(defaults.timeout()).isEqualTo(Duration.ofSeconds(60));
        assertThat(defaults.getCacheSize()).isEqualTo(32);
        assertThat(defaults.size()).isEqualTo(32);
    }

    @Test
    void blankRootsAndANonPositiveTimeoutOrCacheFallBack() {
        ApplicationsProperties properties = new ApplicationsProperties();
        properties.setRoots(null);
        properties.setCloneTimeout(null);
        properties.setCacheSize(0);

        assertThat(properties.getRoots()).isEmpty();
        assertThat(properties.timeout()).isEqualTo(Duration.ofSeconds(60));
        assertThat(properties.size()).isEqualTo(32);

        properties.setRoots(List.of(" ", "/work"));
        properties.setCloneTimeout(Duration.ZERO);
        assertThat(properties.rootPaths()).containsExactly(Path.of("/work"));
        assertThat(properties.timeout()).isEqualTo(Duration.ofSeconds(60));

        properties.setCloneTimeout(Duration.ofSeconds(-1));
        properties.setCacheSize(-4);
        assertThat(properties.timeout()).isEqualTo(Duration.ofSeconds(60));
        assertThat(properties.size()).isEqualTo(32);

        properties.setCloneTimeout(Duration.ofSeconds(15));
        properties.setCacheSize(4);
        assertThat(properties.getCloneTimeout()).isEqualTo(Duration.ofSeconds(15));
        assertThat(properties.timeout()).isEqualTo(Duration.ofSeconds(15));
        assertThat(properties.getCacheSize()).isEqualTo(4);
        assertThat(properties.size()).isEqualTo(4);
    }

    @Test
    void theKeysBindUnderFactoryApplications() {
        ApplicationsProperties bound = new Binder(new MapConfigurationPropertySource(Map.of(
                "factory.applications.roots[0]", "/srv/apps",
                "factory.applications.clone-timeout", "15s",
                "factory.applications.cache-size", "4")))
                .bind("factory.applications", ApplicationsProperties.class).get();

        assertThat(bound.rootPaths()).containsExactly(Path.of("/srv/apps"));
        assertThat(bound.timeout()).isEqualTo(Duration.ofSeconds(15));
        assertThat(bound.size()).isEqualTo(4);
    }
}
