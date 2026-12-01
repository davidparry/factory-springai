package com.davidparry.factory.adapter.messages;

import java.util.Objects;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.run.IntakeMessage;

/**
 * The intake payload: an {@link IntakeMessage} as JSON. Every messages backend carries this on the
 * run queue and nothing else.
 */
public final class IntakeCodec {

    private final JsonMapper json;

    public IntakeCodec(JsonMapper json) {
        this.json = Objects.requireNonNull(json, "json");
    }

    public String encode(IntakeMessage message) {
        return this.json.writeValueAsString(message);
    }

    public IntakeMessage decode(String body) {
        try {
            return this.json.readValue(body, IntakeMessage.class);
        }
        catch (Exception ex) {
            throw new IllegalStateException("Could not read an intake message", ex);
        }
    }
}
