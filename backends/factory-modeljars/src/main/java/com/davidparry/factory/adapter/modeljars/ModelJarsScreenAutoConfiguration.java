package com.davidparry.factory.adapter.modeljars;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelRoleCatalog;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

/**
 * The screen's model when {@code factory.screen.backend} is {@code modeljars}: the model
 * {@code factory.screen.model} names, run as a decision runtime. Startup fails unless
 * {@code factory.screen.num-ctx} is 8192 or more, the model names a marker on the classpath by its full
 * coordinate, it is on {@code factory.models.allowed}, its profile pins the marker's weights and the JVM
 * has the flags inference needs. Nothing loads until the first screen.
 */
@AutoConfiguration
@ConditionalOnBackend(component = BackendComponent.SCREEN, value = "modeljars")
@EnableConfigurationProperties(ModelJarsScreenProperties.class)
public class ModelJarsScreenAutoConfiguration {

    @Bean
    @ConditionalOnBackend(component = BackendComponent.SCREEN, value = "modeljars")
    ModelJarsScreenModel modelJarsScreenModel(ModelJarsScreenProperties properties, ModelProfiles profiles,
            ModelRoleCatalog models) {
        int window = properties.window();
        ModelJarsScreenModel.requireServable(properties.getModel(), ModelJarsCatalog.fromClasspath(), profiles, models,
                ModelJarsSupport.missingJvmFlags());
        return new ModelJarsScreenModel(ModelJarsScreenModel.MODELJARS, properties.getModel(), window);
    }
}
