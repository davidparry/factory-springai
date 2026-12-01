package com.davidparry.factory.e2e;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

import io.floci.testcontainers.gcp.FlociGcpContainer;

import com.davidparry.factory.adapter.aws.AwsEndpoint;
import com.davidparry.factory.adapter.gcp.GcpHttp;

/** Puts a secret where the application's secret reader looks, as a deployment does beforehand. */
final class Secrets {

    /** The variable the e2e profile sets in Failsafe's environment, for the local secret reader. */
    static final String ENVIRONMENT_SECRET = "FACTORY_E2E_SECRET";

    private Secrets() {
    }

    static void onAws(AwsEndpoint endpoint, String name, String value) {
        try (SecretsManagerClient secrets = endpoint.client(SecretsManagerClient.builder())) {
            secrets.createSecret(request -> request.name(name).secretString(value));
        }
    }

    static void onGcp(FlociGcpContainer gcp, String name, String value) {
        GcpHttp http = GcpHttp.emulator(gcp.getEndpoint());
        String secrets = "/v1/projects/" + gcp.getProjectId() + "/secrets";
        http.callOk("POST", secrets + "?secretId=" + name, "{\"replication\":{\"automatic\":{}}}");
        String data = Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
        http.callOk("POST", secrets + "/" + name + ":addVersion", "{\"payload\":{\"data\":\"" + data + "\"}}");
    }

    /**
     * The local reader reads the process environment, which only the JVM's launcher can set, so the
     * secret is {@link #ENVIRONMENT_SECRET} and this checks that it holds {@code value}.
     */
    static String inEnvironment(String value) {
        if (!value.equals(System.getenv(ENVIRONMENT_SECRET))) {
            throw new IllegalStateException("%s is not '%s' in this JVM's environment; the e2e profile's Failsafe sets it"
                    .formatted(ENVIRONMENT_SECRET, value));
        }
        return ENVIRONMENT_SECRET;
    }
}
