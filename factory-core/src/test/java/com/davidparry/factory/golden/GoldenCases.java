package com.davidparry.factory.golden;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.readiness.GoldenCase;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.testsupport.JsonFixtures;

/** Loads golden cases from the test classpath. Production startup does not call this. */
public final class GoldenCases {

    private static final JsonMapper JSON = JsonFixtures.MAPPER;

    private GoldenCases() {
    }

    public static List<GoldenCase> readiness() {
        return List.of(load("golden/readiness/ready-cited.json"), load("golden/readiness/needs-clarification.json"));
    }

    public static GoldenCase readyCited() {
        return load("golden/readiness/ready-cited.json");
    }

    public static GoldenCase load(String resource) {
        try (InputStream in = GoldenCases.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Missing golden case " + resource);
            }
            JsonNode node = JSON.readTree(in);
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
        catch (IOException ex) {
            throw new IllegalStateException("Could not read " + resource, ex);
        }
    }
}
