package com.davidparry.factory.adapter.modeljars;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

/**
 * The screen's decision service when {@code factory.screen.backend} is {@code modeljars}: the model
 * {@code factory.screen.model} names, run as a decision runtime, and registered with Embabel under
 * {@value ModelJarsDecisions#NAME}, the name {@code embabel.models.decision.roles.screen} gives the
 * {@code screen} role. Startup fails unless {@code factory.screen.num-ctx} is 8192 or more, the
 * model names a marker on the classpath by its full coordinate and the JVM has the flags inference
 * needs. Nothing loads until the first screen.
 */
@AutoConfiguration
@ConditionalOnBackend(component = BackendComponent.SCREEN, value = ModelJarsDecisions.NAME)
@EnableConfigurationProperties(ModelJarsScreenProperties.class)
public class ModelJarsScreenAutoConfiguration {

    private static final String KEY = "factory.screen.model";

    @Bean(ModelJarsDecisions.NAME)
    @ConditionalOnBackend(component = BackendComponent.SCREEN, value = ModelJarsDecisions.NAME)
    ModelJarsDecisions modelJarsDecisions(ModelJarsScreenProperties properties) {
        int window = properties.window();
        requireServable(properties.getModel(), ModelJarsCatalog.fromClasspath(), ModelJarsFailures.missingJvmFlags());
        return new ModelJarsDecisions(ModelJarsDecisions.MODELJARS, properties.getModel(), window);
    }

    /**
     * Refuses a model the screen could not open: one not named by the full coordinate of a marker
     * on the classpath, or in a JVM started without the flags inference needs.
     */
    static void requireServable(String model, ModelJarsCatalog catalog, List<String> missingJvmFlags) {
        if (catalog.marker(model).isEmpty()) {
            throw new IllegalStateException(
                    "%s is '%s', which names no ModelJars marker on the classpath; name a packaged marker by its full Maven coordinate, group:artifact:version"
                        .formatted(KEY, model));
        }
        if (!missingJvmFlags.isEmpty()) {
            throw new IllegalStateException(
                    "%s is '%s', which modeljars runs inside this JVM, but the JVM started without %s; start java with %s, or set JDK_JAVA_OPTIONS to them"
                        .formatted(KEY, model, String.join(" and ", missingJvmFlags),
                                String.join(" ", ModelJarsFailures.JVM_FLAGS)));
        }
    }
}
