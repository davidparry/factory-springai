package com.davidparry.factory.adapter.gcp;

import io.floci.testcontainers.gcp.FlociGcpContainer;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.davidparry.factory.testsupport.HttpProbe;
import com.davidparry.factory.testsupport.TestImages;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that the Floci GCP emulator, which this module's contract tests run against, starts,
 * answers the Pub/Sub REST API and hands out a project and emulator hosts, so a failure here points
 * at the emulator rather than an adapter.
 */
@Testcontainers
class FlociGcpSmokeIT {

    @Container
    static final FlociGcpContainer FLOCI_GCP = new FlociGcpContainer(TestImages.FLOCI_GCP);

    @Test
    void startsAndServesTheEmulatedPubSubRestApi() {
        assertThat(FLOCI_GCP.isRunning()).isTrue();

        assertThat(new HttpProbe(FLOCI_GCP.getEndpoint())
                .get("/v1/projects/" + FLOCI_GCP.getProjectId() + "/topics")
                .getStatusCode()
                .value())
                .as("Pub/Sub REST listing answers, so the WorkQueue adapter has something to talk to")
                .isEqualTo(200);
    }

    @Test
    void handsOutTheEmulatorEnvironmentTheGoogleSdksExpect() {
        assertThat(FLOCI_GCP.getProjectId()).isNotBlank();
        assertThat(FLOCI_GCP.getEmulatorHost()).contains(":");
        assertThat(FLOCI_GCP.getEmulatorEnv())
                .as("the Google SDKs are configured by environment variable, not by endpoint override")
                .containsKeys("PUBSUB_EMULATOR_HOST", "FIRESTORE_EMULATOR_HOST");
    }
}
