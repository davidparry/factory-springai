package com.davidparry.factory.adapter.llm;

import java.io.IOException;
import java.util.Objects;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Adds {@code "truncate": false} to Ollama chat requests.
 *
 * <p>By default Ollama fits an overflowing prompt into {@code num_ctx} by dropping its oldest
 * messages, system prompt first, and answers as if nothing happened. With truncation off it answers
 * HTTP 400 "exceeds the available context size" instead, which fails the step as a context-budget
 * error. Spring AI's request type has no such field, so the body is amended on the way out. Other
 * requests pass through untouched.
 */
public final class OllamaNoTruncation implements ClientHttpRequestInterceptor {

    static final String CHAT_PATH = "/api/chat";

    private final JsonMapper mapper;

    public OllamaNoTruncation(JsonMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        if (!HttpMethod.POST.equals(request.getMethod()) || request.getURI().getPath() == null
                || !request.getURI().getPath().endsWith(CHAT_PATH)) {
            return execution.execute(request, body);
        }
        byte[] amended = amend(body);
        if (amended != body) {
            request.getHeaders().setContentLength(amended.length);
        }
        return execution.execute(request, amended);
    }

    byte[] amend(byte[] body) {
        if (body == null || body.length == 0) {
            return body;
        }
        try {
            JsonNode tree = this.mapper.readTree(body);
            if (!(tree instanceof ObjectNode chat) || !chat.has("messages") || chat.has("truncate")) {
                return body;
            }
            chat.put("truncate", false);
            return this.mapper.writeValueAsBytes(chat);
        }
        catch (JacksonException ex) {
            return body;
        }
    }
}
