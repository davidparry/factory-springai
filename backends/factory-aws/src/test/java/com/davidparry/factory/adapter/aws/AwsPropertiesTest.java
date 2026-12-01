package com.davidparry.factory.adapter.aws;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

class AwsPropertiesTest {

    @Test
    void leftEmptyTheAdaptersUseTheRegionsEndpointAndTheDefaultChain() {
        AwsProperties defaults = new AwsProperties();

        assertThat(defaults.getEndpoint()).isEmpty();
        assertThat(defaults.getRegion()).isEqualTo("us-east-1");
        assertThat(defaults.getAccessKey()).isEmpty();
        assertThat(defaults.getSecretKey()).isEmpty();
        assertThat(defaults.endpoint().endpoint()).isNull();
    }

    @Test
    void anEmulatorIsNamedUnderFactoryAws() {
        AwsProperties bound = new Binder(new MapConfigurationPropertySource(Map.of("factory.aws.endpoint",
                "http://localhost:4566", "factory.aws.region", "eu-west-1", "factory.aws.access-key", "test",
                "factory.aws.secret-key", "test-secret"))).bind("factory.aws", AwsProperties.class).get();

        assertThat(bound.getEndpoint()).isEqualTo("http://localhost:4566");
        assertThat(bound.getRegion()).isEqualTo("eu-west-1");
        assertThat(bound.getAccessKey()).isEqualTo("test");
        assertThat(bound.getSecretKey()).isEqualTo("test-secret");
        assertThat(bound.endpoint()).isEqualTo(new AwsEndpoint(URI.create("http://localhost:4566"), "eu-west-1",
                "test", "test-secret"));
    }
}
