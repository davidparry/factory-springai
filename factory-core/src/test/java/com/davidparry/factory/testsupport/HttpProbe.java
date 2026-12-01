package com.davidparry.factory.testsupport;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Reads HTTP endpoints without throwing on error statuses, so a test can assert on a 401 or a 404
 * as easily as on a 200. Used against the application's actuator and against emulator containers.
 * A server that stops answering fails the read within seconds instead of hanging the suite.
 */
public final class HttpProbe {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private static final Duration READ_TIMEOUT = Duration.ofSeconds(15);

    private final RestClient client = RestClient.builder().requestFactory(requestFactory()).build();

    private final String baseUrl;

    public HttpProbe(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public static HttpProbe onLocalPort(int port) {
        return new HttpProbe("http://localhost:" + port);
    }

    /**
     * Takes the path exactly as given. Passing it as a URI rather than a template matters for
     * PromQL queries, whose braces and percent escapes would otherwise be encoded twice.
     */
    public ResponseEntity<String> get(String path) {
        return this.client.get()
                .uri(java.net.URI.create(this.baseUrl + path))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                })
                .toEntity(String.class);
    }

    public String health() {
        return get("/actuator/health").getBody();
    }

    public String prometheusScrape() {
        return get("/actuator/prometheus").getBody();
    }

    private static JdkClientHttpRequestFactory requestFactory() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
        factory.setReadTimeout(READ_TIMEOUT);
        return factory;
    }
}
