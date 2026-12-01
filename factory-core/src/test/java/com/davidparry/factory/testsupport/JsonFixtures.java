package com.davidparry.factory.testsupport;

import java.util.Map;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.JsonMemoryCodec;

public final class JsonFixtures {

    /** A mapper with Jackson's defaults, standing in for the one Boot configures. */
    public static final JsonMapper MAPPER = JsonMapper.builder().build();

    private JsonFixtures() {
    }

    public static JsonMemoryCodec codec() {
        return new JsonMemoryCodec(MAPPER);
    }

    public static String toJson(Map<String, Object> value) {
        try {
            return MAPPER.writeValueAsString(value);
        }
        catch (Exception ex) {
            throw new IllegalArgumentException("Could not serialise test fixture " + value, ex);
        }
    }
}
