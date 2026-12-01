package com.davidparry.factory.adapter.events;

import java.util.Objects;

import tools.jackson.databind.json.JsonMapper;

/** The JSON every board-event publisher sends, so a consumer reads one format whatever the backend. */
public final class BoardEventCodec {

    private final JsonMapper json;

    public BoardEventCodec(JsonMapper json) {
        this.json = Objects.requireNonNull(json, "json");
    }

    public String encode(BoardEvent event) {
        return this.json.writeValueAsString(event);
    }

    public BoardEvent decode(String body) {
        try {
            return this.json.readValue(body, BoardEvent.class);
        }
        catch (Exception ex) {
            throw new IllegalStateException("Could not read a board event", ex);
        }
    }
}
