package com.davidparry.factory.e2e;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import tools.jackson.databind.JsonNode;

import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.TestImages;

/**
 * Anthropic, OpenAI and Ollama as one WireMock container, stubbed through WireMock's admin API.
 * Each stub answers in its provider's wire format, so the application's own Spring AI clients and
 * provider SDKs make every call: the request and credentials they send and the parsing of the reply.
 *
 * <p>A reply is chosen by the model a request names and a phrase from the calling agent's system
 * prompt. A failure matches a marker in the requirements text and wins over every reply.
 */
final class ModelProviderStub {

    static final String ANTHROPIC_KEY = "e2e-anthropic-key";

    static final String OPENAI_KEY = "e2e-openai-key";

    private static final int PORT = 8080;

    private static final int REPLY = 5;

    private static final int FAILURE = 1;

    private static final String CREATED = "2026-01-01T00:00:00Z";

    private final GenericContainer<?> container = new GenericContainer<>(TestImages.WIREMOCK).withExposedPorts(PORT)
            .waitingFor(Wait.forHttp("/__admin/health").forStatusCode(200));

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    void start() {
        this.container.start();
    }

    void stop() {
        this.container.stop();
    }

    String baseUrl() {
        return "http://" + this.container.getHost() + ":" + this.container.getMappedPort(PORT);
    }

    /** Anthropic's Models API describing {@code model}, with thinking, structured outputs and effort. */
    void anthropicModel(String model, int maxInputTokens, int maxOutputTokens) {
        Map<String, Object> supported = object("supported", true);
        stub(REPLY, request("GET", "/v1/models/" + model, anthropicKey(), List.of()), json(200, object(
                "type", "model", "id", model, "display_name", model, "created_at", CREATED,
                "max_input_tokens", maxInputTokens, "max_tokens", maxOutputTokens,
                "capabilities", object(
                        "thinking", object("supported", true, "types", object("adaptive", supported, "enabled", supported)),
                        "structured_outputs", supported,
                        "effort", object("supported", true, "low", supported, "medium", supported, "high", supported)))));
    }

    /** Anthropic's Messages API answering the agent whose system prompt holds {@code agentPhrase} on {@code model}. */
    void anthropicReplies(String model, String agentPhrase, String text) {
        stub(REPLY, request("POST", "/v1/messages", anthropicKey(), List.of(modelIs(model), contains(agentPhrase))),
                anthropicMessage(model, text));
    }

    /** Answers {@code model} when the request does not carry an agent phrase, after the phrase stubs. */
    void anthropicAnswers(String model, String text) {
        stub(REPLY + 1, request("POST", "/v1/messages", anthropicKey(), List.of(modelIs(model))),
                anthropicMessage(model, text));
    }

    private static Map<String, Object> anthropicMessage(String model, String text) {
        return json(200, object("id", "msg_e2e", "type", "message", "role", "assistant", "model", model,
                "content", List.of(object("type", "text", "text", text)), "stop_reason", "end_turn",
                "usage", object("input_tokens", 1200, "output_tokens", 300)));
    }

    /** Anthropic answering 429 to every request that carries {@code marker}, asking to wait {@code seconds}. */
    void anthropicRateLimits(String marker, int seconds) {
        stub(FAILURE, request("POST", "/v1/messages", anthropicKey(), List.of(contains(marker))), object(
                "status", 429,
                "headers", object("Content-Type", "application/json", "retry-after", String.valueOf(seconds)),
                "jsonBody", object("type", "error", "error", object("type", "rate_limit_error", "message", "slow down"))));
    }

    /** OpenAI's Responses API answering the agent whose system prompt holds {@code agentPhrase} on {@code model}. */
    void openAiReplies(String model, String agentPhrase, String text) {
        stub(REPLY, request("POST", "/v1/responses", openAiKey(), List.of(modelIs(model), contains(agentPhrase))),
                json(200, object("id", "resp_e2e", "object", "response", "created_at", 1767225600, "status", "completed",
                        "model", model, "output", List.of(object("type", "message", "id", "msg_e2e", "status",
                                "completed", "role", "assistant", "content", List.of(object("type", "output_text",
                                        "text", text, "annotations", List.of())))),
                        "usage", object("input_tokens", 900, "output_tokens", 100, "total_tokens", 1000,
                                "input_tokens_details", object("cached_tokens", 0, "cache_write_tokens", 0)))));
    }

    /** OpenAI answering {@code status} to every request that carries {@code marker}. */
    void openAiFails(String marker, int status) {
        stub(FAILURE, request("POST", "/v1/responses", openAiKey(), List.of(contains(marker))), json(status,
                object("error", object("message", "the server is overloaded", "type", "server_error"))));
    }

    /** Ollama's {@code /api/tags}: each model pulled at its digest, given as {@code sha256:<hex>}. */
    void ollamaPulled(Map<String, String> digests) {
        List<Map<String, Object>> models = new ArrayList<>();
        digests.forEach((model, digest) -> models.add(object("name", model, "model", model, "modified_at", CREATED,
                "size", 1, "digest", digest.substring(digest.indexOf(':') + 1))));
        stub(REPLY, request("GET", "/api/tags", Map.of(), List.of()), json(200, object("models", models)));
    }

    /** Ollama's {@code /api/show} for {@code model}: its context length and capabilities. */
    void ollamaShows(String model, int contextLength, List<String> capabilities) {
        stub(REPLY, request("POST", "/api/show", Map.of(), List.of(modelIs(model))), json(200, object(
                "model_info", object("general.architecture", "qwen3", "qwen3.context_length", contextLength),
                "capabilities", capabilities, "modified_at", CREATED)));
    }

    /**
     * Ollama's {@code /api/chat} answering the agent whose system prompt holds {@code agentPhrase} on
     * {@code model}. It reports reading a quarter as many tokens as the request has characters, close
     * to what a tokenizer counts, so the truncation guard and the token estimator see a whole prompt.
     */
    void ollamaReplies(String model, String agentPhrase, String text) {
        String body = """
                {"model":%s,"created_at":"%s","message":{"role":"assistant","content":%s},"done":true,\
                "done_reason":"stop","total_duration":1000000,"load_duration":1000,\
                "prompt_eval_count":{{math (size request.body) '/' 4}},"prompt_eval_duration":1000,\
                "eval_count":40,"eval_duration":1000}"""
                .formatted(write(model), CREATED, write(text));
        stub(REPLY, request("POST", "/api/chat", Map.of(), List.of(modelIs(model), contains(agentPhrase))), object(
                "status", 200, "headers", object("Content-Type", "application/json"), "body", body,
                "transformers", List.of("response-template")));
    }

    /** How many requests reached {@code path}, only those whose body holds {@code bodyContains} when it is given. */
    long requests(String method, String path, String bodyContains) {
        Map<String, Object> pattern = object("method", method, "urlPath", path);
        if (bodyContains != null) {
            pattern.put("bodyPatterns", List.of(contains(bodyContains)));
        }
        return admin("POST", "/__admin/requests/count", pattern).path("count").asLong();
    }

    /** The requests no stub matched, for a failure message. */
    String unmatched() {
        StringBuilder found = new StringBuilder();
        for (JsonNode request : admin("GET", "/__admin/requests/unmatched", null).path("requests")) {
            String body = request.path("body").asString("");
            found.append(request.path("method").asString()).append(' ').append(request.path("url").asString())
                    .append(' ').append(body, 0, Math.min(body.length(), 300)).append('\n');
        }
        return found.isEmpty() ? "none" : found.toString();
    }

    private void stub(int priority, Map<String, Object> request, Map<String, Object> response) {
        admin("POST", "/__admin/mappings", object("priority", priority, "request", request, "response", response));
    }

    private static Map<String, Object> request(String method, String path, Map<String, String> headers,
            List<Map<String, Object>> bodyPatterns) {
        Map<String, Object> request = object("method", method, "urlPath", path);
        if (!headers.isEmpty()) {
            Map<String, Object> matchers = new LinkedHashMap<>();
            headers.forEach((name, value) -> matchers.put(name, object("equalTo", value)));
            request.put("headers", matchers);
        }
        if (!bodyPatterns.isEmpty()) {
            request.put("bodyPatterns", bodyPatterns);
        }
        return request;
    }

    /** Anthropic's Java SDK sends an API key as a bearer token, not in {@code x-api-key}. */
    private static Map<String, String> anthropicKey() {
        return Map.of("Authorization", "Bearer " + ANTHROPIC_KEY);
    }

    private static Map<String, String> openAiKey() {
        return Map.of("Authorization", "Bearer " + OPENAI_KEY);
    }

    private static Map<String, Object> modelIs(String model) {
        return object("matchesJsonPath", "$[?(@.model == '" + model + "')]");
    }

    private static Map<String, Object> contains(String text) {
        return object("contains", text);
    }

    private static Map<String, Object> json(int status, Map<String, Object> body) {
        return object("status", status, "headers", object("Content-Type", "application/json"), "jsonBody", body);
    }

    private static Map<String, Object> object(Object... keysAndValues) {
        Map<String, Object> object = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            object.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return object;
    }

    private static String write(Object value) {
        return JsonFixtures.MAPPER.writeValueAsString(value);
    }

    private JsonNode admin(String method, String path, Object body) {
        HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(write(body));
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + path)).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json").method(method, publisher).build();
        try {
            HttpResponse<String> response = this.http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new IllegalStateException("WireMock answered %d to %s %s: %s".formatted(response.statusCode(),
                        method, path, response.body()));
            }
            return JsonFixtures.MAPPER.readTree(response.body().isEmpty() ? "{}" : response.body());
        }
        catch (IOException ex) {
            throw new IllegalStateException("WireMock did not answer " + method + " " + path, ex);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted asking WireMock " + method + " " + path, ex);
        }
    }
}
