package com.davidparry.factory.adapter.aws;

import io.floci.testcontainers.FlociContainer;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.davidparry.factory.testsupport.HttpProbe;
import com.davidparry.factory.testsupport.TestImages;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that the Floci AWS emulator, which this module's contract tests run against, starts,
 * answers HTTP and hands out the region and keys the adapters use, so a failure here points at the
 * emulator rather than an adapter.
 */
@Testcontainers
class FlociAwsSmokeIT {

    @Container
    static final FlociContainer FLOCI = new FlociContainer(TestImages.FLOCI_AWS);

    @Test
    void startsAndServesHttpOnTheAwsEndpoint() {
        assertThat(FLOCI.isRunning()).isTrue();
        assertThat(FLOCI.getEndpoint()).startsWith("http://");

        assertThat(new HttpProbe(FLOCI.getEndpoint()).get("/").getStatusCode().value())
                .as("the emulator answers HTTP rather than refusing the connection")
                .isBetween(200, 599);
    }

    @Test
    void handsOutTheCredentialsAndRegionTheAwsAdaptersWillNeed() {
        assertThat(FLOCI.getRegion()).isNotBlank();
        assertThat(FLOCI.getAccessKey()).isNotBlank();
        assertThat(FLOCI.getSecretKey()).isNotBlank();
    }
}
