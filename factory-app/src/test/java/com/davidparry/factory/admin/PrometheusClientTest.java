package com.davidparry.factory.admin;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.admin.PrometheusClient.PrometheusView;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The Prometheus tab reads every stored series and alert, and stays up when the server does not. */
class PrometheusClientTest {

    private final JsonMapper json = JsonMapper.builder().build();

    private final Instant now = Instant.parse("2026-11-29T20:00:00Z");

    @Test
    void everySeriesAndAlertIsRead() throws Exception {
        List<String> queries = new ArrayList<>();
        HttpServer server = server(queries);
        try {
            PrometheusView view = client("http://127.0.0.1:" + server.getAddress().getPort() + "/").read("15m");
            assertThat(view.available()).isTrue();
            assertThat(view.window()).isEqualTo("15m");
            assertThat(view.series()).hasSize(2);
            assertThat(view.series().get(0).name()).isEqualTo("app_ai_runs_total");
            assertThat(view.series().get(0).labels()).containsEntry("step", "readiness");
            assertThat(view.series().get(0).points()).containsExactly(
                    new PrometheusClient.PointView(1_764_432_000_000L, 2),
                    new PrometheusClient.PointView(1_764_432_015_000L, 3));
            assertThat(view.series().get(1).name()).isEqualTo("up");
            assertThat(view.alerts()).singleElement().satisfies(alert -> {
                assertThat(alert.name()).isEqualTo("GuardrailViolationsFiring");
                assertThat(alert.state()).isEqualTo("firing");
                assertThat(alert.severity()).isEqualTo("warning");
                assertThat(alert.summary()).isEqualTo("Guardrail tool-max violated");
                assertThat(alert.labels()).containsEntry("rule", "tool-max");
            });
            String query = URLDecoder.decode(String.join("\n", queries), StandardCharsets.UTF_8);
            assertThat(query).contains("{__name__=~\".+\"}");
            assertThat(query).contains("step=15s");
            assertThat(query).contains("start=" + this.now.minus(Duration.ofMinutes(15)).getEpochSecond());
            assertThat(query).contains("end=" + this.now.getEpochSecond());
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void seriesWithoutANameOrAUsablePointAreLeftOutAndAnAlertNeedsNoLabels() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/query_range", exchange -> respond(exchange, 200, """
                {"status":"success","data":{"resultType":"matrix","result":[
                  {"metric":{"job":"factory"},"values":[[1764432000,"1"]]},
                  {"values":[[1764432000,"1"]]},
                  {"metric":{"__name__":"app_ai_calls_total","model":"b"},"values":[[1764432000,"4"]]},
                  {"metric":{"__name__":"app_ai_calls_total","model":"a"},"values":["x",[1764432000],[1764432000,""],[1764432000,"5"]]},
                  {"metric":{"__name__":"app_ai_cost","model":"a"},"values":[[1764432000,"NaN"]]}
                ]}}"""));
        server.createContext("/api/v1/alerts", exchange -> respond(exchange, 200, """
                {"status":"success","data":{"alerts":[{
                  "annotations":{"description":"Runs are stuck"},
                  "state":"pending","activeAt":"2026-11-29T19:30:00Z","value":"2"}]}}"""));
        server.start();
        try {
            PrometheusView view = client("http://127.0.0.1:" + server.getAddress().getPort()).read("5m");
            assertThat(view.series()).extracting(series -> series.name() + series.labels())
                    .containsExactly("app_ai_calls_total{model=a}", "app_ai_calls_total{model=b}");
            assertThat(view.series().get(0).points())
                    .containsExactly(new PrometheusClient.PointView(1_764_432_000_000L, 5));
            assertThat(view.alerts()).singleElement().satisfies(alert -> {
                assertThat(alert.name()).isEmpty();
                assertThat(alert.severity()).isEmpty();
                assertThat(alert.labels()).isEmpty();
                assertThat(alert.summary()).isEqualTo("Runs are stuck");
            });
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void aFailedQueryIsNamedByItsStatusWhenPrometheusGivesNoErrorAndALongErrorIsCut() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            if (calls.getAndIncrement() == 0) {
                respond(exchange, 200, "{\"status\":\"error\"}");
            }
            else {
                respond(exchange, 422, "{\"status\":\"error\",\"error\":\"" + "x".repeat(200) + "\"}");
            }
        });
        server.start();
        try {
            PrometheusClient client = client("http://127.0.0.1:" + server.getAddress().getPort());

            assertThat(client.read("5m").message()).endsWith("did not answer: Prometheus answered 200");
            assertThat(client.read("5m").message()).endsWith(": " + "x".repeat(180));
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void anInterruptedReadKeepsTheInterruptAndAFailureWithoutAMessageIsNamedByItsKind() throws Exception {
        HttpClient interrupted = mock(HttpClient.class);
        when(interrupted.send(any(), any())).thenThrow(new InterruptedException());
        HttpClient silent = mock(HttpClient.class);
        when(silent.send(any(), any())).thenThrow(new IOException(), new IOException("  "));
        PrometheusClient quiet = new PrometheusClient("http://prometheus.example.test", silent, clock(), this.json);

        PrometheusView stopped = new PrometheusClient("http://prometheus.example.test", interrupted, clock(), this.json)
                .read("5m");
        boolean flagged = Thread.interrupted();

        assertThat(stopped.message()).isEqualTo("Prometheus at http://prometheus.example.test did not answer.");
        assertThat(flagged).as("the interrupt is kept for the caller").isTrue();
        assertThat(quiet.read("5m").message()).endsWith("did not answer: IOException");
        assertThat(quiet.read("5m").message()).endsWith("did not answer: IOException");
    }

    @Test
    void aBlankUrlDoesNotCallPrometheus() {
        PrometheusView view = new PrometheusClient("  ", HttpClient.newHttpClient(), this.clock(), this.json).read("5m");
        assertThat(view.available()).isFalse();
        assertThat(view.message()).contains("not configured");
        assertThat(view.series()).isEmpty();
        assertThat(view.alerts()).isEmpty();
    }

    @Test
    void aRefusedConnectionAndAPrometheusErrorStayUnavailable() throws Exception {
        PrometheusView refused = client("http://127.0.0.1:1").read("1h");
        assertThat(refused.available()).isFalse();
        assertThat(refused.message()).contains("did not answer");
        assertThat(refused.series()).isEmpty();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> respond(exchange, 400, "{\"status\":\"error\",\"error\":\"too many samples\"}"));
        server.start();
        try {
            PrometheusView error = client("http://127.0.0.1:" + server.getAddress().getPort()).read("6h");
            assertThat(error.available()).isFalse();
            assertThat(error.message()).contains("too many samples");
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void aWindowItDoesNotOfferIsRejectedAndSoIsAUrlThatIsNotHttp() {
        PrometheusClient client = client("http://127.0.0.1:9");
        assertThatThrownBy(() -> client.read("2d")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A Prometheus window is 5m, 15m, 1h or 6h");
        assertThatThrownBy(() -> client("ftp://files.example/prometheus")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("factory.prometheus.url is not an http URL");
        assertThatThrownBy(() -> client("http:prometheus")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("factory.prometheus.url is not an http URL");
        assertThatCode(() -> client("https://prometheus.example.test/")).doesNotThrowAnyException();
    }

    private PrometheusClient client(String url) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(300)).build();
        return new PrometheusClient(url, http, clock(), this.json);
    }

    private Clock clock() {
        return Clock.fixed(this.now, ZoneOffset.UTC);
    }

    private HttpServer server(List<String> queries) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/query_range", exchange -> {
            queries.add(exchange.getRequestURI().getRawQuery());
            respond(exchange, 200, """
                    {"status":"success","data":{"resultType":"matrix","result":[
                      {"metric":{"__name__":"up","job":"factory"},"values":[[1764432000,"1"]]},
                      {"metric":{"__name__":"app_ai_runs_total","step":"readiness"},"values":[[1764432000,"2"],[1764432015,"3"],[1764432030,"+Inf"]]}
                    ]}}""");
        });
        server.createContext("/api/v1/alerts", exchange -> respond(exchange, 200, """
                {"status":"success","data":{"alerts":[{
                  "labels":{"alertname":"GuardrailViolationsFiring","severity":"warning","rule":"tool-max"},
                  "annotations":{"summary":"Guardrail tool-max violated"},
                  "state":"firing","activeAt":"2026-11-29T19:00:00Z","value":"1"}]}}"""));
        server.start();
        return server;
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
