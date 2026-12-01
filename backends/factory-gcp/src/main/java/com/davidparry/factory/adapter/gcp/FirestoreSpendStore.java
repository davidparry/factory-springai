package com.davidparry.factory.adapter.gcp;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import com.google.api.core.ApiFuture;
import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.api.gax.grpc.InstantiatingGrpcChannelProvider;
import com.google.auth.Credentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import io.grpc.ManagedChannelBuilder;

import com.davidparry.factory.adapter.llm.SpendStore;

/**
 * Spend rows as Firestore documents under {@code spend}, each with a random id so processes
 * recording at the same millisecond keep both rows. On Google the client uses its own TLS host and
 * the given credentials; an emulator such as Floci serves the same gRPC API in plaintext.
 */
public final class FirestoreSpendStore implements SpendStore, AutoCloseable {

    private final Firestore firestore;

    FirestoreSpendStore(FirestoreOptions options) {
        this.firestore = options.getService();
    }

    /** An emulator's plaintext gRPC endpoint, with Firestore's emulator credentials. */
    public static FirestoreSpendStore emulator(String endpoint, String project) {
        return new FirestoreSpendStore(emulatorOptions(endpoint, project));
    }

    /** Google's Firestore over TLS, each call authorized by the credentials. */
    public static FirestoreSpendStore google(String project, Credentials credentials) {
        return new FirestoreSpendStore(googleOptions(project, credentials));
    }

    static FirestoreOptions emulatorOptions(String endpoint, String project) {
        URI uri = URI.create(endpoint);
        if (uri.getHost() == null || uri.getPort() < 0) {
            throw new IllegalArgumentException("A Firestore endpoint needs a host and port");
        }
        String host = uri.getHost();
        int port = uri.getPort();
        InstantiatingGrpcChannelProvider channels = InstantiatingGrpcChannelProvider.newBuilder()
                .setEndpoint(host + ":" + port)
                .setChannelConfigurator(ignored -> plaintext(host, port))
                .build();
        return FirestoreOptions.newBuilder()
                .setProjectId(project)
                .setChannelProvider(channels)
                .setCredentialsProvider(FixedCredentialsProvider.create(new FirestoreOptions.EmulatorCredentials()))
                .build();
    }

    static FirestoreOptions googleOptions(String project, Credentials credentials) {
        return FirestoreOptions.newBuilder()
                .setProjectId(project)
                .setCredentials(Objects.requireNonNull(credentials, "credentials"))
                .build();
    }

    @Override
    public void add(String key, Instant at, long tokens, long costMicros) {
        String id = at.toEpochMilli() + "-" + UUID.randomUUID();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("key", key);
        fields.put("at", at.toEpochMilli());
        fields.put("tokens", tokens);
        fields.put("cost", costMicros);
        await(this.firestore.collection("spend").document(id).set(fields));
    }

    @Override
    public List<Entry> since(String key, Instant since) {
        List<Entry> rows = new ArrayList<>();
        for (QueryDocumentSnapshot document : await(this.firestore.collection("spend").whereEqualTo("key", key).get())
                .getDocuments()) {
            Long at = document.getLong("at");
            if (at == null) {
                continue;
            }
            Instant when = Instant.ofEpochMilli(at);
            if (when.isBefore(since)) {
                continue;
            }
            rows.add(new Entry(when, number(document, "tokens"), number(document, "cost")));
        }
        return rows;
    }

    @Override
    public void close() {
        try {
            this.firestore.close();
        }
        catch (Exception ex) {
            throw new IllegalStateException("Firestore client did not close", ex);
        }
    }

    @SuppressWarnings("rawtypes")
    private static ManagedChannelBuilder plaintext(String host, int port) {
        ManagedChannelBuilder builder = ManagedChannelBuilder.forAddress(host, port);
        builder.usePlaintext();
        return builder;
    }

    private static long number(QueryDocumentSnapshot document, String name) {
        Long value = document.getLong(name);
        return value == null ? 0 : value;
    }

    private static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Firestore call was interrupted", ex);
        }
        catch (ExecutionException ex) {
            throw new IllegalStateException("Firestore call failed", ex);
        }
    }
}
