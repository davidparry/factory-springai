package com.davidparry.factory.adapter.assurance;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.assurance.Rubric;

import tools.jackson.databind.json.JsonMapper;

/** The rubrics the packs declare, one {@code rubric.json} beside an agent's {@code agent.md}. */
public final class RubricCatalog {

    static final String PATTERN = "classpath*:agents/*/rubric.json";

    private final ResourcePatternResolver resolver;

    private final JsonMapper json;

    public RubricCatalog(ResourcePatternResolver resolver, JsonMapper json) {
        this.resolver = resolver;
        this.json = json;
    }

    /** Every declared rubric, keyed by the agent whose directory holds it. */
    public Map<AgentId, Rubric> load() {
        Map<AgentId, Rubric> rubrics = new LinkedHashMap<>();
        for (Resource resource : resources()) {
            String directory = resource.getFilename() == null ? "" : parent(resource);
            Rubric rubric = read(resource);
            if (rubric.criteria().isEmpty()) {
                throw new IllegalStateException("The rubric of " + directory + " names no criteria");
            }
            rubrics.put(new AgentId(directory), rubric);
        }
        return Map.copyOf(rubrics);
    }

    private String parent(Resource resource) {
        try {
            String path = resource.getURL().getPath();
            String[] parts = path.split("/");
            return parts[parts.length - 2];
        }
        catch (IOException ex) {
            throw new IllegalStateException("A rubric has no directory", ex);
        }
    }

    private Rubric read(Resource resource) {
        try {
            return this.json.readValue(resource.getInputStream(), Rubric.class);
        }
        catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("The rubric " + resource + " cannot be read", ex);
        }
    }

    private List<Resource> resources() {
        try {
            return List.of(this.resolver.getResources(PATTERN));
        }
        catch (IOException ex) {
            throw new IllegalStateException("The rubrics cannot be scanned", ex);
        }
    }
}
