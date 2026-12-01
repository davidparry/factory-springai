package com.davidparry.factory.adapter.gcp;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import com.google.api.core.ApiFuture;
import com.google.auth.Credentials;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.QuerySnapshot;
import com.google.cloud.firestore.WriteResult;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.llm.SpendStore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Answers.RETURNS_DEFAULTS;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;

class FirestoreSpendStoreTest {

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final Firestore firestore = mock(Firestore.class, RETURNS_DEEP_STUBS);

    /**
     * Builds the Google options and checks the project, the {@code firestore.googleapis.com} host and
     * the credentials.
     */
    @Test
    void googleIsFirestoresOwnTlsHostWithTheCredentials() {
        Credentials token = GoogleCredentials.create(new AccessToken("ya29.test", null));

        FirestoreOptions options = FirestoreSpendStore.googleOptions("factory-prod", token);

        assertThat(options.getProjectId()).isEqualTo("factory-prod");
        assertThat(options.getHost()).contains("firestore.googleapis.com");
        assertThat(options.getCredentials()).isSameAs(token);
    }

    @Test
    void anEmulatorIsReachedWithEmulatorCredentials() throws IOException {
        FirestoreOptions options = FirestoreSpendStore.emulatorOptions("http://localhost:8080", "floci");

        assertThat(options.getProjectId()).isEqualTo("floci");
        assertThat(options.getCredentialsProvider().getCredentials())
                .isInstanceOf(FirestoreOptions.EmulatorCredentials.class);
    }

    @Test
    void anEmulatorEndpointNeedsAHostAndPort() {
        assertThatIllegalArgumentException().isThrownBy(() -> FirestoreSpendStore.emulatorOptions("http://localhost", "p"))
                .withMessage("A Firestore endpoint needs a host and port");
        assertThatIllegalArgumentException().isThrownBy(() -> FirestoreSpendStore.emulatorOptions("localhost:8080", "p"))
                .withMessage("A Firestore endpoint needs a host and port");
    }

    @Test
    void aRowWithoutATimeIsSkippedAndAMissingCountIsZero() throws Exception {
        QuerySnapshot snapshot = mock(QuerySnapshot.class);
        given(snapshot.getDocuments()).willReturn(List.of(row(null, 5L, 7L), row(NOW.toEpochMilli(), null, null)));
        given(this.firestore.collection("spend").whereEqualTo("key", "decision").get()).willReturn(answering(snapshot));

        assertThat(store().since("decision", NOW.minusSeconds(60))).containsExactly(new SpendStore.Entry(NOW, 0, 0));
    }

    @Test
    void anInterruptedCallKeepsTheInterruptAndAFailedOneSaysSo() throws Exception {
        ApiFuture<WriteResult> interrupted = failing(new InterruptedException());
        given(this.firestore.collection("spend").document(anyString()).set(anyMap())).willReturn(interrupted);
        try {
            assertThatIllegalStateException().isThrownBy(() -> store().add("decision", NOW, 10, 20))
                    .withMessage("Firestore call was interrupted");
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }

        ApiFuture<WriteResult> failed = failing(new ExecutionException(new IllegalStateException("UNAVAILABLE")));
        given(this.firestore.collection("spend").document(anyString()).set(anyMap())).willReturn(failed);
        assertThatIllegalStateException().isThrownBy(() -> store().add("decision", NOW, 10, 20))
                .withMessage("Firestore call failed");
    }

    @Test
    void aClientThatWillNotCloseSaysSo() throws Exception {
        willThrow(new Exception("channel stuck")).given(this.firestore).close();

        assertThatIllegalStateException().isThrownBy(() -> store().close())
                .withMessage("Firestore client did not close");
    }

    private FirestoreSpendStore store() {
        FirestoreOptions options = mock(FirestoreOptions.class);
        given(options.getService()).willReturn(this.firestore);
        return new FirestoreSpendStore(options);
    }

    private static QueryDocumentSnapshot row(Long at, Long tokens, Long cost) {
        Map<String, Long> fields = new HashMap<>();
        fields.put("at", at);
        fields.put("tokens", tokens);
        fields.put("cost", cost);
        return mock(QueryDocumentSnapshot.class, call -> "getLong".equals(call.getMethod().getName())
                ? fields.get(call.<String>getArgument(0)) : RETURNS_DEFAULTS.answer(call));
    }

    @SuppressWarnings("unchecked")
    private static <T> ApiFuture<T> answering(T value) {
        return mock(ApiFuture.class,
                call -> "get".equals(call.getMethod().getName()) ? value : RETURNS_DEFAULTS.answer(call));
    }

    @SuppressWarnings("unchecked")
    private static <T> ApiFuture<T> failing(Exception failure) {
        return mock(ApiFuture.class, call -> {
            if ("get".equals(call.getMethod().getName())) {
                throw failure;
            }
            return RETURNS_DEFAULTS.answer(call);
        });
    }
}
