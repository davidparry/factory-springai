package com.davidparry.factory.adapter.redis;

import java.util.List;
import java.util.Map;

import tools.jackson.databind.json.JsonMapper;

/**
 * Memory documents as the JSON strings the scripts store, and the replies scripts hand back. The
 * documents hold only strings, numbers, booleans and lists of maps, so a default mapper reads them
 * exactly.
 */
final class RedisDocuments {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private RedisDocuments() {
    }

    static String write(Map<String, Object> fields) {
        return JSON.writeValueAsString(fields);
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> read(String json) {
        return JSON.readValue(json, Map.class);
    }

    static long number(List<?> reply, int index) {
        return ((Number) reply.get(index)).longValue();
    }

    static List<String> texts(Object reply) {
        return ((List<?>) reply).stream().map(String.class::cast).toList();
    }
}
