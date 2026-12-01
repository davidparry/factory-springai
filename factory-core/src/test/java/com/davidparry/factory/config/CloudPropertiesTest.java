package com.davidparry.factory.config;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

class CloudPropertiesTest {

    /**
     * The defaults: {@code factory-runs} for the queue and the bucket, {@code factory-run-status}
     * for the topic, and {@code factory-model-key} for the secret name, which no production code
     * reads.
     */
    @Test
    void everyBackendSharesTheSameNamesUnlessConfigured() {
        CloudProperties defaults = new CloudProperties();

        assertThat(defaults.getMessages().getQueue()).isEqualTo("factory-runs");
        assertThat(defaults.getMessages().getTopic()).isEqualTo("factory-run-status");
        assertThat(defaults.getArchive().getBucket()).isEqualTo("factory-runs");
        assertThat(defaults.getSecrets().getName()).isEqualTo("factory-model-key");
    }

    @Test
    void theNamesBindUnderFactory() {
        CloudProperties bound = new Binder(new MapConfigurationPropertySource(Map.of("factory.messages.queue",
                "runs-eu", "factory.messages.topic", "status-eu", "factory.archive.bucket", "archive-eu",
                "factory.secrets.name", "model-key-eu"))).bind("factory", CloudProperties.class).get();

        assertThat(bound.getMessages().getQueue()).isEqualTo("runs-eu");
        assertThat(bound.getMessages().getTopic()).isEqualTo("status-eu");
        assertThat(bound.getArchive().getBucket()).isEqualTo("archive-eu");
        assertThat(bound.getSecrets().getName()).isEqualTo("model-key-eu");
    }
}
