package com.davidparry.factory.adapter.gcp;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.davidparry.factory.adapter.secrets.SecretReader;

/**
 * The {@link SecretReader} on Secret Manager: reads the latest version of the named secret in the
 * project. A missing secret is reported as absent, so the caller fails the same way it does for a
 * missing environment variable. The application only reads secrets: a deployment stores each one
 * beforehand.
 */
public final class GcpSecretReader implements SecretReader {

    private static final Pattern DATA = Pattern.compile("\"data\"\\s*:\\s*\"([^\"]*)\"");

    private final GcpHttp http;

    private final String project;

    public GcpSecretReader(GcpHttp http, String project) {
        this.http = http;
        this.project = project;
    }

    @Override
    public String read(String name) {
        GcpHttp.GcpResponse response = this.http.call("GET",
                "/v1/projects/" + this.project + "/secrets/" + name + "/versions/latest:access", null);
        if (response.status() == 404) {
            return null;
        }
        if (response.status() < 200 || response.status() >= 300) {
            throw new IllegalStateException("Secret Manager returned " + response.status());
        }
        Matcher matcher = DATA.matcher(response.body());
        if (!matcher.find()) {
            return null;
        }
        return new String(Base64.getDecoder().decode(matcher.group(1)), StandardCharsets.UTF_8);
    }
}
