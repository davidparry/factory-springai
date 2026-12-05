package com.davidparry.factory.adapter.gcp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class GcpPropertiesTest {

    @Test
    void anEndpointMeansAnEmulatorAndNoneMeansGoogle() {
        GcpProperties gcp = new GcpProperties();

        assertThat(gcp.emulated()).isFalse();
        gcp.setEndpoint(null);
        assertThat(gcp.emulated()).isFalse();
        gcp.setEndpoint(" ");
        assertThat(gcp.emulated()).isFalse();
        gcp.setEndpoint("http://localhost:4588");
        assertThat(gcp.emulated()).isTrue();
        assertThat(gcp.getEndpoint()).isEqualTo("http://localhost:4588");
    }

    @Test
    void theProjectIsRequiredOnceABeanNeedsIt() {
        GcpProperties gcp = new GcpProperties();

        assertThatIllegalStateException().isThrownBy(gcp::requiredProject).withMessageContaining("factory.gcp.project");
        gcp.setProject(null);
        assertThatIllegalStateException().isThrownBy(gcp::requiredProject);
        gcp.setProject("factory-test");
        assertThat(gcp.requiredProject()).isEqualTo("factory-test");
        assertThat(gcp.getProject()).isEqualTo("factory-test");
    }
}
