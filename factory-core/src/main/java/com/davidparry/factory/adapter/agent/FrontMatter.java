package com.davidparry.factory.adapter.agent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.yaml.snakeyaml.Yaml;

/**
 * Splits an optional YAML front matter block from a markdown body. The attributes are the parsed
 * YAML as it stands, a key without a value included, for {@code YamlBinding} to bind and check.
 */
public final class FrontMatter {

    private FrontMatter() {
    }

    /**
     * The front matter and stripped body of {@code raw}; text that does not open with
     * {@code ---} is all body, and an unclosed block or one that is not a YAML mapping is refused.
     */
    public static Parsed parse(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Document text is required");
        }
        String text = raw.strip();
        if (!text.startsWith("---")) {
            return new Parsed(Map.of(), raw.strip());
        }
        int end = text.indexOf("\n---", 3);
        if (end < 0) {
            throw new IllegalArgumentException("Front matter is missing a closing ---");
        }
        String yamlBlock = text.substring(3, end).strip();
        String body = text.substring(end + 4).strip();
        Map<String, Object> attributes = yamlBlock.isEmpty() ? Map.of() : load(yamlBlock);
        return new Parsed(attributes, body);
    }

    private static Map<String, Object> load(String yamlBlock) {
        return switch (new Yaml().load(yamlBlock)) {
            case null -> Map.of();
            case Map<?, ?> map -> {
                Map<String, Object> attributes = new LinkedHashMap<>();
                map.forEach((key, value) -> attributes.put(String.valueOf(key), value));
                yield attributes;
            }
            default -> throw new IllegalArgumentException("Front matter must be a YAML mapping");
        };
    }

    /** A document's front matter attributes, empty when it has none, and its body. */
    public record Parsed(Map<String, Object> attributes, String body) {

        public Parsed {
            attributes = (attributes != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(attributes)) : Map.of();
            body = (body != null) ? body : "";
        }
    }
}
