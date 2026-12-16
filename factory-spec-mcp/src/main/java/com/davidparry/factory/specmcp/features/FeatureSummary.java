package com.davidparry.factory.specmcp.features;

import java.util.LinkedHashMap;
import java.util.Map;

/** One feature file as a listing shows it: where it is, its name, and how many scenarios it holds. */
public record FeatureSummary(String path, String name, int scenarioCount) {

    /** The summary as ordered JSON members. */
    public Map<String, Object> tree() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("path", this.path);
        out.put("name", this.name);
        out.put("scenarioCount", this.scenarioCount);
        return out;
    }
}
