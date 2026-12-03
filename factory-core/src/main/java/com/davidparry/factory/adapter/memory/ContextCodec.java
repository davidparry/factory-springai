package com.davidparry.factory.adapter.memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import com.embabel.agent.core.Context;

/**
 * Writes a context's objects as JSON a backend can store, each with the name of its type, and reads
 * them back. Only the factory's own types are read back: a stored type name outside
 * {@code com.davidparry.factory} is refused rather than loaded.
 */
public final class ContextCodec {

    static final String TRUSTED = "com.davidparry.factory.";

    private final JsonMapper json;

    public ContextCodec(JsonMapper json) {
        this.json = Objects.requireNonNull(json, "json");
    }

    /** Each object of {@code context} as its type name and its JSON. */
    public List<Map<String, String>> objects(Context context) {
        List<Map<String, String>> encoded = new ArrayList<>();
        for (Object value : context.getObjects()) {
            Map<String, String> entry = new LinkedHashMap<>();
            entry.put("type", value.getClass().getName());
            entry.put("value", this.json.writeValueAsString(value));
            encoded.add(entry);
        }
        return encoded;
    }

    /** The context {@code objects} encode, read at {@code version}. */
    public FactoryContext context(String id, long version, List<? extends Map<String, ?>> objects) {
        List<Object> decoded = new ArrayList<>();
        for (Map<String, ?> entry : objects) {
            decoded.add(read(String.valueOf(entry.get("type")), String.valueOf(entry.get("value"))));
        }
        return new FactoryContext(id, version, decoded);
    }

    /** {@code context}'s objects as one JSON array, for a backend that keeps its id and version beside them. */
    public String writeObjects(Context context) {
        ArrayNode array = this.json.createArrayNode();
        objects(context).forEach(entry -> array.addObject().put("type", entry.get("type")).put("value",
                entry.get("value")));
        return this.json.writeValueAsString(array);
    }

    /** The context whose objects {@link #writeObjects} wrote, read at {@code version}. */
    public FactoryContext readObjects(String id, long version, String objects) {
        return context(id, version, entries(this.json.readTree(objects)));
    }

    /** {@code context} as one JSON document: its id, its version and its objects. */
    public String write(FactoryContext context) {
        ObjectNode root = this.json.createObjectNode();
        root.put("id", context.getId());
        root.put("version", context.version());
        ArrayNode array = root.putArray("objects");
        objects(context).forEach(entry -> array.addObject().put("type", entry.get("type")).put("value",
                entry.get("value")));
        return this.json.writeValueAsString(root);
    }

    /** The context a document {@link #write} wrote holds. */
    public FactoryContext read(String document) {
        JsonNode root = this.json.readTree(document);
        return context(root.path("id").asString(), root.path("version").asLong(), entries(root.path("objects")));
    }

    private static List<Map<String, String>> entries(JsonNode array) {
        List<Map<String, String>> objects = new ArrayList<>();
        for (JsonNode entry : array) {
            objects.add(Map.of("type", entry.path("type").asString(), "value", entry.path("value").asString()));
        }
        return objects;
    }

    private Object read(String type, String value) {
        if (!type.startsWith(TRUSTED)) {
            throw new IllegalStateException("A context holds a " + type + ", which is not a factory type");
        }
        try {
            return this.json.readValue(value, Class.forName(type, false, ContextCodec.class.getClassLoader()));
        }
        catch (ClassNotFoundException ex) {
            throw new IllegalStateException("A context holds a " + type + ", which this build does not have", ex);
        }
    }
}
