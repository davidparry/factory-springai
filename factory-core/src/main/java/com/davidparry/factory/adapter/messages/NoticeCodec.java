package com.davidparry.factory.adapter.messages;

import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.run.StatusNotice;

/**
 * The status payload: work, status and reason, the request a run waiting for a person stops at,
 * and the questions a run waiting for answers asks. Prompt text is not a field. A notice without a
 * request has no request key, and one that asks nothing has no questions key, so it reads as it did
 * before either existed.
 */
public final class NoticeCodec {

    private final JsonMapper json;

    public NoticeCodec(JsonMapper json) {
        this.json = Objects.requireNonNull(json, "json").rebuild()
                .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(JsonInclude.Include.NON_NULL))
                .withConfigOverride(List.class, override -> override.setInclude(
                        JsonInclude.Value.construct(JsonInclude.Include.NON_EMPTY, JsonInclude.Include.USE_DEFAULTS)))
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
