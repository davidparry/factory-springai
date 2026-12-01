package com.davidparry.factory.adapter.gcp;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModules;

import static org.assertj.core.api.Assertions.assertThat;

class GcpModuleTest {

    private final FactoryModules modules = FactoryModules.load(getClass().getClassLoader());

    @Test
    void theModuleIsFoundOnTheClasspath() {
        assertThat(this.modules.names()).contains("gcp");
    }

    @Test
    void gcpServesMessagesArchiveAndSecretsAndFirestoreServesSpend() {
        assertThat(this.modules.backends(BackendComponent.MESSAGES)).contains("gcp").doesNotContain("firestore");
        assertThat(this.modules.backends(BackendComponent.ARCHIVE)).contains("gcp");
        assertThat(this.modules.backends(BackendComponent.SECRETS)).contains("gcp");
        assertThat(this.modules.backends(BackendComponent.SPEND)).contains("firestore").doesNotContain("gcp");
        assertThat(this.modules.backends(BackendComponent.BOARD)).doesNotContain("gcp", "firestore");
    }
}
