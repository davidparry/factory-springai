package com.davidparry.factory.admin;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Reads every series and alert a Prometheus server has stored. {@code factory.prometheus.url} names
 * the server. When it is blank, the Prometheus tab says none is configured. The query is fixed: the
 * tab cannot send its own PromQL.
 */
public class PrometheusClient {

    private final String baseUrl;

    private final HttpClient http;

    private final Clock clock;

    private final JsonMapper json;

    public PrometheusClient(String url, HttpClient http, Clock clock, JsonMapper json) {
        this.baseUrl = normalize(url);
        this.http = http;
        this.clock = clock;
        this.json = json;
    }

    /**
     * Every stored series and alert over {@code 5m}, {@code 15m}, {@code 1h} or {@code 6h}. A
     * server that does not answer leaves the series empty and says why.
     */
    public PrometheusView read(String window) {
        Window span = window(window);
        if (this.baseUrl.isEmpty()) {
            return unavailable(span.name(), "Prometheus is not configured. Set factory.prometheus.url.");
        }
        try {
            Instant end = this.clock.instant();
            Instant start = end.minus(span.duration());
            JsonNode range = get("/api/v1/query_range?query=" + encoded("{__name__=~\".+\"}") + "&start="
                    + start.getEpochSecond() + "&end=" + end.getEpochSecond() + "&step=" + span.step());
            JsonNode alerts = get("/api/v1/alerts");
            return new PrometheusView(true, "", span.name(), alertViews(alerts), seriesViews(range));
        }
        catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return unavailable(span.name(), "Prometheus at " + this.baseUrl + " did not answer.");
        }
        catch (IOException | RuntimeException failure) {
            return unavailable(span.name(),
                    "Prometheus at " + this.baseUrl + " did not answer: " + reason(failure));
        }
    }

    private JsonNode get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(this.baseUrl + path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = this.http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        JsonNode body = this.json.readTree(response.body());
        if (response.statusCode() != 200 || !"success".equals(body.path("status").asString())) {
            String error = body.path("error").asString("");
            throw new IOException(error.isBlank() ? "Prometheus answered " + response.statusCode() : error);
        }
        return body;
    }

    private static String normalize(String url) {
        if (url == null || url.isBlank()) {
            return "";
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        URI uri = URI.create(trimmed);
        if ((!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme())) || uri.getHost() == null) {
            throw new IllegalArgumentException("factory.prometheus.url is not an http URL");
        }
        return trimmed;
    }

    private static Window window(String name) {
        if (name == null) {
            throw new IllegalArgumentException("A Prometheus window is 5m, 15m, 1h or 6h");
        }
        return switch (name) {
            case "5m" -> new Window(name, Duration.ofMinutes(5), "5s");
            case "15m" -> new Window(name, Duration.ofMinutes(15), "15s");
            case "1h" -> new Window(name, Duration.ofHours(1), "30s");
            case "6h" -> new Window(name, Duration.ofHours(6), "60s");
            default -> throw new IllegalArgumentException("A Prometheus window is 5m, 15m, 1h or 6h");
        };
    }

    private static List<AlertView> alertViews(JsonNode root) {
        List<AlertView> alerts = new ArrayList<>();
        for (JsonNode alert : root.path("data").path("alerts")) {
            JsonNode labels = alert.path("labels");
            Map<String, String> extra = new TreeMap<>();
            if (labels instanceof ObjectNode object) {
                for (String field : object.propertyNames()) {
                    if (!"alertname".equals(field) && !"severity".equals(field)) {
                        extra.put(field, object.path(field).asString());
                    }
                }
            }
            String summary = alert.path("annotations").path("summary").asString("");
            if (summary.isEmpty()) {
                summary = alert.path("annotations").path("description").asString("");
            }
            alerts.add(new AlertView(labels.path("alertname").asString(""), alert.path("state").asString(""),
                    labels.path("severity").asString(""), summary, alert.path("activeAt").asString(""),
                    alert.path("value").asString(""), extra));
        }
        return List.copyOf(alerts);
    }

    private static List<SeriesView> seriesViews(JsonNode root) {
        List<SeriesView> series = new ArrayList<>();
        for (JsonNode item : root.path("data").path("result")) {
            JsonNode metric = item.path("metric");
            String name = metric.path("__name__").asString("");
            if (name.isEmpty()) {
                continue;
            }
            Map<String, String> labels = new TreeMap<>();
            if (metric instanceof ObjectNode object) {
                for (String field : object.propertyNames()) {
                    if (!"__name__".equals(field)) {
                        labels.put(field, object.path(field).asString());
                    }
                }
            }
            List<PointView> points = new ArrayList<>();
            for (JsonNode sample : item.path("values")) {
                if (!sample.isArray() || sample.size() < 2) {
                    continue;
                }
                Double value = number(sample.get(1).asString());
                if (value == null) {
                    continue;
                }
                points.add(new PointView(Math.round(sample.get(0).asDouble() * 1000d), value));
            }
            if (!points.isEmpty()) {
                series.add(new SeriesView(name, labels, List.copyOf(points)));
            }
        }
        series.sort(Comparator.comparing(SeriesView::name).thenComparing(view -> String.join(",", view.labels().values())));
        return List.copyOf(series);
    }

    private static Double number(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            double value = Double.parseDouble(raw);
            return Double.isFinite(value) ? value : null;
        }
        catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String encoded(String query) {
        return URLEncoder.encode(query, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String reason(Throwable failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) {
            return failure.getClass().getSimpleName();
        }
        String oneLine = message.replaceAll("\\s+", " ").trim();
        return oneLine.length() <= 180 ? oneLine : oneLine.substring(0, 180);
    }

    private static PrometheusView unavailable(String window, String message) {
        return new PrometheusView(false, message, window, List.of(), List.of());
    }

    private record Window(String name, Duration duration, String step) {
    }

    /** Whether Prometheus answered, and the series and alerts it returned. */
    public record PrometheusView(boolean available, String message, String window, List<AlertView> alerts,
            List<SeriesView> series) {
    }

    /** One alert Prometheus is firing or holding pending. */
    public record AlertView(String name, String state, String severity, String summary, String activeAt, String value,
            Map<String, String> labels) {
    }

    /** One stored series. Labels omit the metric name. Points are epoch milliseconds and a finite value. */
    public record SeriesView(String name, Map<String, String> labels, List<PointView> points) {
    }

    /** One sample. */
    public record PointView(long time, double value) {
    }
}
