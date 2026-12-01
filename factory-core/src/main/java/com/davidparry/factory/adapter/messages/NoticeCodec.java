package com.davidparry.factory.adapter.messages;

import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.run.StatusNotice;

/**
 * The status payload: work, status and reason, and the request a run waiting for a person stops at.
 * Prompt text is not a field, and a notice without a request has no request key.
 */
public final class NoticeCodec {

    private final JsonMapper json;

    public NoticeCodec(JsonMapper json) {
        this.json = Objects.requireNonNull(json, "json").rebuild()
                .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(JsonInclude.Include.NON_NULL))
                .build();
    }

    public String encode(StatusNotice notice) {
        return this.json.writeValueAsString(notice);
    }

    public StatusNotice decode(String body) {
        try {
            return this.json.readValue(body, StatusNotice.class);
        }
        catch (Exception ex) {
            throw new IllegalStateException("Could not read a status notice", ex);
        }
    }
}
