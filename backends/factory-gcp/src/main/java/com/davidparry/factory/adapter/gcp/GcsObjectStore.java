package com.davidparry.factory.adapter.gcp;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import com.davidparry.factory.adapter.archive.ObjectStore;

/**
 * The {@link ObjectStore} on Cloud Storage for the run archive: the bucket is named on each call,
 * the object name is the work id and the body is a summary of the completed run and its blackboard.
 * An upload that finds no bucket creates it in the project and uploads again, so a bucket made
 * beforehand needs no permission to create one.
 */
public final class GcsObjectStore implements ObjectStore {

    private final GcpHttp http;

    private final String project;

    public GcsObjectStore(GcpHttp http, String project) {
        this.http = http;
        this.project = project;
    }

    @Override
    public void put(String bucket, String key, String body) {
        String upload = "/upload/storage/v1/b/" + bucket + "/o?uploadType=media&name="
                + URLEncoder.encode(key, StandardCharsets.UTF_8);
        GcpHttp.GcpResponse response = this.http.media("POST", upload, body);
        if (response.status() == 404) {
            this.http.callOk("POST", "/storage/v1/b?project=" + this.project, "{\"name\":\"" + bucket + "\"}");
            response = this.http.media("POST", upload, body);
        }
        if (response.status() < 200 || response.status() >= 300) {
            throw new IllegalStateException("GCS upload returned " + response.status());
        }
    }

    @Override
    public Optional<String> get(String bucket, String key) {
        String name = URLEncoder.encode(key, StandardCharsets.UTF_8);
        GcpHttp.GcpResponse response = this.http.call("GET",
                "/storage/v1/b/" + bucket + "/o/" + name + "?alt=media", null);
        if (response.status() == 404) {
            return Optional.empty();
        }
        if (response.status() < 200 || response.status() >= 300) {
            throw new IllegalStateException("GCS read returned " + response.status());
        }
        return Optional.of(response.body());
    }
}
