package com.davidparry.factory.adapter.aws;

import java.io.ByteArrayInputStream;
import java.net.URI;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.awscore.client.builder.AwsClientBuilder;
import software.amazon.awssdk.profiles.ProfileFile;
import software.amazon.awssdk.regions.Region;

/**
 * The region, credentials and endpoint one AWS adapter uses. A null endpoint leaves the SDK on the
 * region's own endpoints, and null keys leave it on its default credential chain: system
 * properties, environment, web identity, profile, then the container or instance role. Floci
 * supplies an endpoint and keys in tests. Clients built from keys ignore the machine's AWS profile,
 * so a local {@code use_fips_endpoint} value cannot stop the emulator clients from building.
 */
public record AwsEndpoint(URI endpoint, String region, String accessKey, String secretKey) {

    private static final ProfileFile EMPTY_PROFILE = ProfileFile.builder()
            .content(new ByteArrayInputStream(new byte[0]))
            .type(ProfileFile.Type.CONFIGURATION)
            .build();

    public AwsEndpoint {
        if (blank(region)) {
            throw new IllegalArgumentException("An AWS endpoint needs a region");
        }
        if (blank(accessKey) != blank(secretKey)) {
            throw new IllegalArgumentException(
                    "An AWS endpoint needs both an access key and a secret key, or neither for the default credential chain");
        }
        if (blank(accessKey)) {
            accessKey = null;
            secretKey = null;
        }
    }

    /** Blank values mean none: no endpoint override, or no keys. */
    public static AwsEndpoint of(String endpoint, String region, String accessKey, String secretKey) {
        return new AwsEndpoint(blank(endpoint) ? null : URI.create(endpoint), region, accessKey, secretKey);
    }

    /** Gives an SDK client builder the region and, when set, the endpoint override and the keys. */
    public <B extends AwsClientBuilder<B, C>, C> B apply(B builder) {
        builder.region(Region.of(this.region));
        if (this.endpoint != null) {
            builder.endpointOverride(this.endpoint);
        }
        if (this.accessKey != null) {
            builder.credentialsProvider(
                    StaticCredentialsProvider.create(AwsBasicCredentials.create(this.accessKey, this.secretKey)))
                    .fipsEnabled(false)
                    .dualstackEnabled(false)
                    .overrideConfiguration(config -> config.defaultProfileFile(EMPTY_PROFILE));
        }
        return builder;
    }

    /** Builds the client {@link #apply} sets up. */
    public <B extends AwsClientBuilder<B, C>, C> C client(B builder) {
        return apply(builder).build();
    }

    /** Leaves the secret key out, so an endpoint can be logged. */
    @Override
    public String toString() {
        return "AwsEndpoint[endpoint=%s, region=%s, accessKey=%s]".formatted(this.endpoint, this.region, this.accessKey);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
