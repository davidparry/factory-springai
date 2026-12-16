package com.davidparry.factory.specmcp.features;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One feature file in full, as {@code feature_read} reports it: its tags with {@code @}, the comment lines
 * above the feature keyword, the narrative under it one line per entry, its scenarios, and the comment
 * block that closes the file.
 */
public record FeatureDoc(String path, String name, List<String> tags, List<String> comments, List<String> description,
        List<ScenarioDoc> scenarios, List<String> trailing) {

    /** The file as {@code feature_list} reports it. */
    public FeatureSummary summary() {
        return new FeatureSummary(this.path, this.name, this.scenarios.size());
    }

    /** Every tag the feature or any of its scenarios carries, each once, the feature's first. */
    public List<String> allTags() {
        List<String> tags = new ArrayList<>(this.tags);
        this.scenarios.stream().flatMap(scenario -> scenario.tags().stream()).forEach(tag -> {
            if (!tags.contains(tag)) {
                tags.add(tag);
            }
        });
        return tags;
    }

    /** The file as ordered JSON members, empty header, narrative and closing block left out. */
    public Map<String, Object> tree() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("path", this.path);
        out.put("name", this.name);
        out.put("tags", this.tags);
        if (!this.comments.isEmpty()) {
            out.put("comments", this.comments);
        }
        if (!this.description.isEmpty()) {
            out.put("description", this.description);
        }
        out.put("scenarios", this.scenarios.stream().map(ScenarioDoc::tree).toList());
        if (!this.trailing.isEmpty()) {
            out.put("trailing", this.trailing);
        }
        return out;
    }
}
