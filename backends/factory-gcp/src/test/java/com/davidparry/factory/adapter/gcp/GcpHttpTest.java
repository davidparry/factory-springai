package com.davidparry.factory.adapter.gcp;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;

import com.google.auth.Credentials;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GcpHttpTest {

    private final StubGcp stub;

    GcpHttpTest() throws IOException {
        this.stub = new StubGcp();
    }

    @AfterEach
    void stop() {
        this.stub.close();
    }

    @Test
    void anEmulatorCallCarriesNoAuthorization() {
        GcpHttp.emulator(this.stub.endpoint()).call("GET", "/v1/projects/p/topics", null);

        assertThat(this.stub.last().header("Authorization")).isNull();
    }

    /**
     * Sends a call to a local stub server in Google mode and checks the {@code Authorization: Bearer}
     * header; {@link #anEmulatorCallCarriesNoAuthorization} checks that emulator mode sends none.
     */
    @Test
    void aGoogleCallCarriesTheCredentialsBearerToken() {
        GcpHttp google = GcpHttp.google(URI.create(this.stub.endpoint()),
                GoogleCredentials.create(new AccessToken("ya29.test", null)));

        google.call("GET", "/v1/projects/p/topics", null);

        assertThat(this.stub.last().header("Authorization")).isEqualTo("Bearer ya29.test");
    }

    @Test
    void googleHasAHostForEachService() {
        Credentials token = GoogleCredentials.create(new AccessToken("ya29.test", null));

        assertThat(GcpHttp.google(GcpHttp.PUBSUB, token).base()).isEqualTo("https://pubsub.googleapis.com");
        assertThat(GcpHttp.google(GcpHttp.STORAGE, token).base()).isEqualTo("https://storage.googleapis.com");
        assertThat(GcpHttp.google(GcpHttp.SECRET_MANAGER, token).base())
                .isEqualTo("https://secretmanager.googleapis.com");
    }

    @Test
    void credentialsThatCannotAuthorizeFailTheCallBeforeItIsSent() throws IOException {
        Credentials broken = mock(Credentials.class);
        when(broken.getRequestMetadata(any(URI.class))).thenThrow(new IOException("no token"));

        assertThatIllegalStateException()
                .isThrownBy(() -> GcpHttp.google(URI.create(this.stub.endpoint()), broken).call("GET", "/v1/x", null))
                .withMessage("Google credentials could not authorize the call to /v1/x");
        assertThat(this.stub.requests()).isEmpty();
    }

    @Test
    void aTrailingSlashOnTheEndpointIsDropped() {
        GcpHttp.emulator(this.stub.endpoint() + "/").call("GET", "/v1/x", null);

        assertThat(this.stub.last().path()).isEqualTo("/v1/x");
    }

    @Test
    void aBlankEndpointIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> GcpHttp.emulator(" "));
        assertThatIllegalArgumentException().isThrownBy(() -> GcpHttp.emulator(null));
    }

    @Test
    void eachBodyIsSentWithItsContentType() {
        GcpHttp http = GcpHttp.emulator(this.stub.endpoint());

        http.call("POST", "/json", "{}");
        assertThat(this.stub.last().header("Content-Type")).isEqualTo("application/json");
        http.media("POST", "/media", "requirements");
        assertThat(this.stub.last().header("Content-Type")).isEqualTo("text/plain");
        assertThat(this.stub.last().body()).isEqualTo("requirements");
        http.call("GET", "/none", null);
        assertThat(this.stub.last().header("Content-Type")).isNull();
    }

    @Test
    void callOkTakesAlreadyThereAsDoneAndRefusesAnyOtherFailure() {
        this.stub.on("PUT", "/exists", 409, "{}").on("PUT", "/denied", 403, "{}");
        GcpHttp http = GcpHttp.emulator(this.stub.endpoint());

        http.callOk("PUT", "/exists", "{}");
        assertThatIllegalStateException().isThrownBy(() -> http.callOk("PUT", "/denied", "{}"))
                .withMessage("GCP PUT /denied returned 403");
    }

    @Test
    void onlyA2xxStatusIsOk() {
        assertThat(new GcpHttp.GcpResponse(199, "").ok()).isFalse();
        assertThat(new GcpHttp.GcpResponse(200, "").ok()).isTrue();
        assertThat(new GcpHttp.GcpResponse(299, "").ok()).isTrue();
        assertThat(new GcpHttp.GcpResponse(300, "").ok()).isFalse();
    }

    @Test
    void anAnswerWithNoBodyHasAnEmptyOne() {
        this.stub.on("DELETE", "/v1/x", 204, "");

        assertThat(GcpHttp.emulator(this.stub.endpoint()).call("DELETE", "/v1/x", null))
                .isEqualTo(new GcpHttp.GcpResponse(204, ""));
    }

    @Test
    void anAnswerSlowerThanTheRequestTimeoutTimesOut() {
        this.stub.on("POST", "/slow", new StubGcp.Answer(200, "{}", Duration.ofSeconds(2)));
        GcpHttp http = new GcpHttp(this.stub.endpoint(), null, Duration.ofSeconds(1), Duration.ofMillis(200));

        assertThatThrownBy(() -> http.call("POST", "/slow", "{}")).isInstanceOf(GcpHttp.TimedOut.class)
                .hasMessage("GCP call to /slow timed out");
    }

    @Test
    void aRefusedConnectionFails() {
        assertThatIllegalStateException().isThrownBy(() -> GcpHttp.emulator("http://127.0.0.1:1").call("GET", "/x", null))
                .withMessage("GCP call to /x failed")
                .isNotInstanceOf(GcpHttp.TimedOut.class);
    }

    @Test
    void anInterruptedCallGivesUpAndKeepsTheInterrupt() {
        GcpHttp http = GcpHttp.emulator(this.stub.endpoint());
        Thread.currentThread().interrupt();
        try {
            assertThatIllegalStateException().isThrownBy(() -> http.call("GET", "/x", null))
                    .withMessage("GCP call to /x was interrupted");
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
    }
}
