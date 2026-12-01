package com.davidparry.factory.adapter.gcp;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import io.floci.testcontainers.gcp.FlociGcpContainer;

import com.davidparry.factory.testsupport.TestImages;

/**
 * One floci-gcp for every GCP contract test, started on first use. Each test names its own topics,
 * buckets, keys and secrets, so they share it without seeing each other's data.
 */
final class FlociGcp {

    private static final FlociGcpContainer FLOCI = new FlociGcpContainer(TestImages.FLOCI_GCP);

    static {
        FLOCI.start();
    }

    static final String PROJECT = FLOCI.getProjectId();

    private FlociGcp() {
    }

    static String endpoint() {
        return FLOCI.getEndpoint();
    }

    static GcpHttp http() {
        return GcpHttp.emulator(FLOCI.getEndpoint());
    }

    /** Stores a secret with one version holding the value, as a deployment would beforehand. */
    static void putSecret(String name, String value) {
        GcpHttp http = http();
        http.callOk("POST", "/v1/projects/" + PROJECT + "/secrets?secretId=" + name,
                "{\"replication\":{\"automatic\":{}}}");
        String data = Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
        http.callOk("POST", "/v1/projects/" + PROJECT + "/secrets/" + name + ":addVersion",
                "{\"payload\":{\"data\":\"" + data + "\"}}");
    }
}
