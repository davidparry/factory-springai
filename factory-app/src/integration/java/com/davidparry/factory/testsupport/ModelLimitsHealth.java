package com.davidparry.factory.testsupport;

import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

/**
 * The model limits check as {@code /actuator/health} shows it: the response's status code, the
 * {@code modelLimits} component's status and each checked model's status, by model name. Only
 * the local profile shows these details to an anonymous caller.
 */
public record ModelLimitsHealth(HttpStatusCode code, String status, Map<String, String> models) {

    public static ModelLimitsHealth onLocalPort(int port) {
        ResponseEntity<String> health = HttpProbe.onLocalPort(port).get("/actuator/health");
        JsonNode component = readTree(health.getBody()).path("components").path("modelLimits");
        Map<String, String> models = new LinkedHashMap<>();
        component.path("details").properties().forEach(check -> models.put(check.getValue().path("model").asText(),
                check.getValue().path("status").asText()));
        return new ModelLimitsHealth(health.getStatusCode(), component.path("status").asText(), models);
    }

    private static JsonNode readTree(String json) {
        try {
            return new ObjectMapper().readTree(json == null ? "{}" : json);
        }
        catch (JsonProcessingException ex) {
            throw new IllegalStateException("/actuator/health did not answer with JSON", ex);
        }
    }
}
