package com.davidparry.factory.adapter.gcp;

import java.io.IOException;

import com.google.auth.oauth2.GoogleCredentials;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

class GcpAutoConfigurationTest {

    @Test
    void credentialsFoundAreScopedToGoogleCloud() {
        GoogleCredentials found = mock(GoogleCredentials.class);
        GoogleCredentials scoped = mock(GoogleCredentials.class);
        given(found.createScoped(GcpAutoConfiguration.CLOUD_PLATFORM)).willReturn(scoped);

        assertThat(GcpAutoConfiguration.scoped(() -> found)).isSameAs(scoped);
    }

    @Test
    void theCredentialsBeanIsWhatTheApplicationDefaultLookupFindsScoped() {
        GoogleCredentials found = mock(GoogleCredentials.class);
        GoogleCredentials scoped = mock(GoogleCredentials.class);
        given(found.createScoped(GcpAutoConfiguration.CLOUD_PLATFORM)).willReturn(scoped);

        assertThat(new GcpAutoConfiguration(() -> found).gcpCredentials()).isSameAs(scoped);
    }

    @Test
    void noCredentialsSaysWhatToSet() {
        IOException none = new IOException("The Application Default Credentials are not available");

        assertThatIllegalStateException().isThrownBy(() -> GcpAutoConfiguration.scoped(() -> {
            throw none;
        })).withMessageContaining("GOOGLE_APPLICATION_CREDENTIALS").withMessageContaining("factory.gcp.endpoint")
                .withCause(none);
    }
}
