package com.davidparry.factory.adapter.aws;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.auth.credentials.internal.WebIdentityCredentialsUtils;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Builds real clients in both modes; building one calls nothing. */
class AwsEndpointTest {

    private static final String CONFIG_FILE = "aws.configFile";

    @Test
    void anEmulatorEndpointAndItsKeysAreUsedAsGiven() {
        AwsEndpoint emulator = AwsEndpoint.of("http://localhost:4566", "eu-west-1", "AKIDEXAMPLE", "SECRET");

        try (SqsClient sqs = emulator.client(SqsClient.builder())) {
            assertThat(sqs.serviceClientConfiguration().endpointOverride()).contains(URI.create("http://localhost:4566"));
            assertThat(sqs.serviceClientConfiguration().region()).isEqualTo(Region.EU_WEST_1);
            assertThat(sqs.serviceClientConfiguration().credentialsProvider())
                    .isInstanceOfSatisfying(StaticCredentialsProvider.class, keys -> assertThat(keys.resolveCredentials()
                            .accessKeyId()).isEqualTo("AKIDEXAMPLE"));
        }
    }

    /**
     * Builds a client the way production does: no endpoint override and no static keys. Without keys
     * the SDK reads the AWS profile, so the machine's own is swapped for an empty one.
     */
    @Test
    void withoutAnEndpointOrKeysTheSdkPicksTheRegionsEndpointAndItsDefaultChain(@TempDir Path directory)
            throws IOException {
        AwsEndpoint production = AwsEndpoint.of("", "eu-west-1", " ", null);

        assertThat(production.endpoint()).isNull();
        assertThat(production.accessKey()).isNull();
        assertThat(production.secretKey()).isNull();
        String machineProfile = System.setProperty(CONFIG_FILE, Files.createFile(directory.resolve("config")).toString());
        try (SqsClient sqs = production.client(SqsClient.builder())) {
            assertThat(sqs.serviceClientConfiguration().endpointOverride()).isEmpty();
            assertThat(sqs.serviceClientConfiguration().region()).isEqualTo(Region.EU_WEST_1);
            assertThat(sqs.serviceClientConfiguration().credentialsProvider())
                    .isNotInstanceOf(StaticCredentialsProvider.class);
        }
        finally {
            if (machineProfile == null) {
                System.clearProperty(CONFIG_FILE);
            }
            else {
                System.setProperty(CONFIG_FILE, machineProfile);
            }
        }
    }

    @Test
    void oneKeyWithoutTheOtherIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> AwsEndpoint.of("", "us-east-1", "AKIDEXAMPLE", ""))
                .withMessageContaining("both an access key and a secret key");
        assertThatIllegalArgumentException().isThrownBy(() -> AwsEndpoint.of("", "us-east-1", null, "SECRET"))
                .withMessageContaining("both an access key and a secret key");
    }

    @Test
    void aRegionIsRequired() {
        assertThatIllegalArgumentException().isThrownBy(() -> AwsEndpoint.of("", " ", null, null))
                .withMessage("An AWS endpoint needs a region");
    }

    @Test
    void theSecretKeyIsNeverPrinted() {
        assertThat(AwsEndpoint.of("http://localhost:4566", "us-east-1", "AKIDEXAMPLE", "SECRET"))
                .hasToString("AwsEndpoint[endpoint=http://localhost:4566, region=us-east-1, accessKey=AKIDEXAMPLE]");
    }

    /**
     * The default chain loads web identity, as on EKS, from the sts module, and without it fails only
     * when credentials are first needed.
     */
    @Test
    void theStsModuleIsThereForWebIdentity() {
        assertThat(WebIdentityCredentialsUtils.factory()).isNotNull();
    }
}
