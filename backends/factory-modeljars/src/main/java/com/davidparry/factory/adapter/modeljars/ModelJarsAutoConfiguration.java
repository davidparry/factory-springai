package com.davidparry.factory.adapter.modeljars;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * The modeljars provider's support, built whenever the module is packaged, as core's providers' are:
 * settings and packs choose a provider for each agent, so no backend names this one. Nothing loads
 * until a call names a model.
 */
@AutoConfiguration
@EnableConfigurationProperties(ModelJarsProperties.class)
public class ModelJarsAutoConfiguration {

    @Bean
    ModelJarsSupport modelJarsSupport(ModelJarsProperties properties,
            ObjectProvider<ObservationRegistry> observations) {
        ModelJarsChatModel model = new ModelJarsChatModel(ModelJarsChatModel.MODELJARS,
                observations.getIfUnique(() -> ObservationRegistry.NOOP), properties.turns());
        return new ModelJarsSupport(model, ModelJarsCatalog.fromClasspath(), ModelJarsSupport::missingJvmFlags);
    }
}
