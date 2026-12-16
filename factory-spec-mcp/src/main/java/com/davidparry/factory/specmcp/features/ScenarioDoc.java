package com.davidparry.factory.specmcp.features;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One scenario: its name, its tags with {@code @}, and its steps as written, keyword first. */
public record ScenarioDoc(String name, List<String> tags, List<String> steps) {

    /** The scenario as ordered JSON members. */
    public Map<String, Object> tree() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", this.name);
        out.put("tags", this.tags);
        out.put("steps", this.steps);
        return out;
    }
}
