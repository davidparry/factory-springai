package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.readiness.GoldenCase;
import com.davidparry.factory.domain.readiness.ReadinessStatus;

/**
 * The saved readiness cases under {@code golden/readiness} on the classpath: what the golden tests
 * judge, and what {@link ReadinessCanary} replays when it is on. A case names its status and the
 * acceptance criteria a verdict must cite; an unknown status, or a case that cannot be read or
 * parsed, fails the load. There are two cases, and they live in this repository beside the
 * readiness prompt they judge.
 */
public final class GoldenSet {

    /** The readiness cases, in the order they are replayed. */
    public static final List<String> READINESS = List.of("golden/readiness/ready-cited.json",
            "golden/readiness/needs-clarification.json");

    private GoldenSet() {
    }

    public static List<GoldenCase> readiness(JsonMapper json) {
        return READINESS.stream().map(resource -> load(json, resource)).toList();
    }

    public static GoldenCase load(JsonMapper json, String resource) {
        return load(json, resource, GoldenSet.class.getClassLoader());
    }

    static GoldenCase load(JsonMapper json, String resource, ClassLoader loader) {
        try (InputStream in = loader.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Missing golden case " + resource);
            }
            JsonNode node = json.readTree(in);
            String status = node.path("status").asString();
            ReadinessStatus parsed;
            try {
                parsed = ReadinessStatus.valueOf(status);
            }
            catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                        "Golden case " + node.path("name").asString() + " names unknown status " + status, ex);
            }
            List<String> citations = new ArrayList<>();
            node.path("requiredCitations").forEach(id -> citations.add(id.asString()));
            return new GoldenCase(node.path("name").asString(), node.path("requirements").asString(), parsed,
                    citations);
        }
        catch (IOException | JacksonException ex) {
            throw new IllegalStateException("Could not read " + resource, ex);
        }
    }
}
