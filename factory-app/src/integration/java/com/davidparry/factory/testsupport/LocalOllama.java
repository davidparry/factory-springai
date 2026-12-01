package com.davidparry.factory.testsupport;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;

/**
 * The Ollama runtime on this machine, for the opt-in live suite.
 *
 * <p>The application never pulls a model ({@code pull-model-strategy: never}), so a missing model
 * would otherwise surface as a 404 from the first chat call. This fails before that, with the
 * command that fixes it.
 */
public final class LocalOllama {

    private static final String DEFAULT_BASE_URL = "http://localhost:11434";

    private final String baseUrl;

    private LocalOllama(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /** Reads {@code OLLAMA_BASE_URL}, the variable {@code application.yml} reads. */
    public static LocalOllama fromEnvironment() {
        String configured = System.getenv("OLLAMA_BASE_URL");
        return new LocalOllama(configured == null || configured.isBlank() ? DEFAULT_BASE_URL : configured);
    }

    public String baseUrl() {
        return this.baseUrl;
    }

    public boolean hasPulled(String model) {
        return pulledModels().contains(withTag(model));
    }

    public void requirePulled(String... models) {
        Set<String> pulled = pulledModels();
        List<String> missing = List.of(models).stream().filter(model -> !pulled.contains(withTag(model))).toList();
        if (!missing.isEmpty()) {
            throw new IllegalStateException(("Ollama at %s has not pulled %s. Run `ollama pull <model>`, or pick "
                    + "pulled models with -Dlive.decision.model and -Dlive.design.model. Pulled: %s")
                    .formatted(this.baseUrl, missing, pulled));
        }
    }

    private Set<String> pulledModels() {
        ResponseEntity<String> tags;
        try {
            tags = new HttpProbe(this.baseUrl).get("/api/tags");
        }
        catch (ResourceAccessException ex) {
            throw new IllegalStateException(
                    "No Ollama runtime answers at %s. Start Ollama, or point OLLAMA_BASE_URL at one."
                            .formatted(this.baseUrl), ex);
        }
        if (!tags.getStatusCode().is2xxSuccessful() || tags.getBody() == null) {
            throw new IllegalStateException(
                    "Ollama at %s answered %s to /api/tags".formatted(this.baseUrl, tags.getStatusCode()));
        }
        Set<String> names = new LinkedHashSet<>();
        for (JsonNode model : readTree(tags.getBody()).path("models")) {
            names.add(withTag(model.path("name").asText()));
        }
        return names;
    }

    /** Ollama treats {@code llama3.2} and {@code llama3.2:latest} as the same model. */
    private static String withTag(String model) {
        return model.contains(":") ? model : model + ":latest";
    }

    private static JsonNode readTree(String json) {
        try {
            return new ObjectMapper().readTree(json);
        }
        catch (JsonProcessingException ex) {
            throw new IllegalStateException("Ollama's /api/tags did not answer with JSON", ex);
        }
    }
}
