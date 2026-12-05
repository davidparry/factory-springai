package com.davidparry.factory.adapter.gcp;

import java.io.IOException;
import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** What a stub can answer and floci-gcp will not: slow pulls, refusals and missing buckets. */
class GcpAdapterFailuresTest {

    private static final String SUBSCRIPTION = "/v1/projects/p/subscriptions/runs";

    private static final String UPLOAD = "/upload/storage/v1/b/runs/o?uploadType=media&name=work-1";

    private static final String CREATE_BUCKET = "/storage/v1/b?project=p";

    private final StubGcp stub;

    GcpAdapterFailuresTest() throws IOException {
        this.stub = new StubGcp();
    }

    @AfterEach
    void stop() {
        this.stub.close();
    }

    @Test
    void aPullThatOutlastsTheRequestTimeoutReadsAsEmpty() {
        this.stub.on("POST", SUBSCRIPTION + ":pull", new StubGcp.Answer(200, "{}", Duration.ofSeconds(2)));
        GcpHttp http = new GcpHttp(this.stub.endpoint(), null, Duration.ofSeconds(1), Duration.ofMillis(200));

        assertThat(new PubSubMessageQueue(http, "p", "runs").receive(10)).isEmpty();
    }

    @Test
    void aRefusedPullFails() {
        this.stub.on("POST", SUBSCRIPTION + ":pull", 403, "{\"error\":{}}");
        PubSubMessageQueue queue = new PubSubMessageQueue(GcpHttp.emulator(this.stub.endpoint()), "p", "runs");

        assertThatIllegalStateException().isThrownBy(() -> queue.receive(10)).withMessage("Pub/Sub pull returned 403");
    }

    @Test
    void aPullFromASubscriptionThatIsGoneOrThatAnswersNothingIsEmpty() {
        this.stub.on("POST", SUBSCRIPTION + ":pull", 404, "{\"error\":{\"code\":404}}")
                .on("POST", SUBSCRIPTION + ":pull", 200, "");
        PubSubMessageQueue queue = new PubSubMessageQueue(GcpHttp.emulator(this.stub.endpoint()), "p", "runs");

        assertThat(queue.receive(10)).isEmpty();
        assertThat(queue.receive(10)).isEmpty();
        assertThat(this.stub.requests()).extracting(StubGcp.Request::path).doesNotContain(SUBSCRIPTION + ":acknowledge");
    }

    @Test
    void aBucketThatIsThereIsNeverCreated() {
        new GcsObjectStore(GcpHttp.emulator(this.stub.endpoint()), "p").put("runs", "work-1", "requirements");

        assertThat(this.stub.requests()).extracting(StubGcp.Request::path).containsExactly(UPLOAD);
    }

    @Test
    void anUploadThatFindsNoBucketCreatesItThenUploadsAgain() {
        this.stub.on("POST", UPLOAD, 404, "{\"error\":{\"code\":404}}");

        new GcsObjectStore(GcpHttp.emulator(this.stub.endpoint()), "p").put("runs", "work-1", "requirements");

        assertThat(this.stub.requests()).extracting(StubGcp.Request::path).containsExactly(UPLOAD, CREATE_BUCKET, UPLOAD);
        assertThat(this.stub.requests().get(1).body()).isEqualTo("{\"name\":\"runs\"}");
    }

    @Test
    void aRefusedUploadFails() {
        this.stub.on("POST", UPLOAD, 403, "{}");
        GcsObjectStore store = new GcsObjectStore(GcpHttp.emulator(this.stub.endpoint()), "p");

        assertThatIllegalStateException().isThrownBy(() -> store.put("runs", "work-1", "requirements"))
                .withMessage("GCS upload returned 403");
    }

    @Test
    void aRefusedReadFails() {
        this.stub.on("GET", "/storage/v1/b/runs/o/work-1?alt=media", 500, "{}");
        GcsObjectStore store = new GcsObjectStore(GcpHttp.emulator(this.stub.endpoint()), "p");

        assertThatIllegalStateException().isThrownBy(() -> store.get("runs", "work-1"))
                .withMessage("GCS read returned 500");
    }

    @Test
    void aRefusedSecretReadFailsAndAVersionWithoutDataReadsAsAbsent() {
        String latest = "/v1/projects/p/secrets/key/versions/latest:access";
        this.stub.on("GET", latest, 403, "{}").on("GET", latest, 200, "{\"name\":\"key\"}");
        GcpSecretReader secrets = new GcpSecretReader(GcpHttp.emulator(this.stub.endpoint()), "p");

        assertThatIllegalStateException().isThrownBy(() -> secrets.read("key"))
                .withMessage("Secret Manager returned 403");
        assertThat(secrets.read("key")).isNull();
    }
}
