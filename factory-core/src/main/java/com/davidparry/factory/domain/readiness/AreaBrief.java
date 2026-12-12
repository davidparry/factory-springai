package com.davidparry.factory.domain.readiness;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The stored reading of one area: its source hash and the capped excerpt a model is shown when it
 * asks for that area. The subject in long-term memory is {@code architecture:<url>#<areaId>}.
 */
public record AreaBrief(String url, String id, String sourceHash, String text) {

    public AreaBrief {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sourceHash, "sourceHash");
        text = text == null ? "" : text;
    }

    /** The proposition text: the fields, then a line {@code ---}, then the excerpt. */
    public String stored() {
        return "url: " + this.url + "\n"
                + "area: " + this.id + "\n"
                + "source-hash: " + this.sourceHash + "\n"
                + "---\n"
                + this.text;
    }

    /** The brief {@link #stored()} wrote. A missing field is refused. */
    public static AreaBrief parse(String stored) {
        int split = stored.indexOf("\n---\n");
        if (split < 0) {
            throw new IllegalArgumentException("An area brief needs a --- line before its text");
        }
        Map<String, String> fields = fields(stored.substring(0, split));
        for (String key : List.of("url", "area", "source-hash")) {
            if (!fields.containsKey(key) || fields.get(key).isBlank()) {
                throw new IllegalArgumentException("An area brief needs " + key);
            }
        }
        return new AreaBrief(fields.get("url"), fields.get("area"), fields.get("source-hash"),
                stored.substring(split + "\n---\n".length()));
    }

    private static Map<String, String> fields(String header) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (String line : header.split("\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                fields.put(line.substring(0, colon).strip(), line.substring(colon + 1).strip());
            }
        }
        return fields;
    }
}
