package com.davidparry.factory.adapter.events;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoardEventTest {

    private static final Instant AT = Instant.parse("2026-11-23T12:00:00Z");

    private static final BoardEvent EVENT = new BoardEvent(BoardEvent.Kind.APPENDED, "REQ-1", 4, "it", "PriorAnswer",
            "action:readiness", AT, "{\"text\":\"Must charge in EUR.\"}");

    private final BoardEventCodec codec = new BoardEventCodec(JsonFixtures.MAPPER);

    @Test
    void theTextFormLeavesThePayloadOut() {
        assertThat(EVENT.toString()).contains("REQ-1", "it", "PriorAnswer", "action:readiness")
            .doesNotContain("EUR");
    }

    @Test
    void everyFieldButThePayloadIsRequired() {
        assertThatThrownBy(() -> new BoardEvent(null, "REQ-1", 1, "it", "PriorAnswer", "run", AT, null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("kind");
        assertThatThrownBy(() -> new BoardEvent(BoardEvent.Kind.APPENDED, null, 1, "it", "PriorAnswer", "run", AT, null))
            .hasMessage("work");
        assertThatThrownBy(() -> new BoardEvent(BoardEvent.Kind.APPENDED, "REQ-1", 1, null, "PriorAnswer", "run", AT, null))
            .hasMessage("slice");
        assertThatThrownBy(() -> new BoardEvent(BoardEvent.Kind.APPENDED, "REQ-1", 1, "it", null, "run", AT, null))
            .hasMessage("type");
        assertThatThrownBy(() -> new BoardEvent(BoardEvent.Kind.APPENDED, "REQ-1", 1, "it", "PriorAnswer", null, AT, null))
            .hasMessage("producer");
        assertThatThrownBy(() -> new BoardEvent(BoardEvent.Kind.APPENDED, "REQ-1", 1, "it", "PriorAnswer", "run", null,
                null))
            .hasMessage("recordedAt");
    }

    /** {@link BoardEventCodec} reads back an event equal to the one it wrote, payload included. */
    @Test
    void anEventSurvivesTheWireExactly() {
        assertThat(this.codec.decode(this.codec.encode(EVENT))).isEqualTo(EVENT);
    }

    @Test
    void theWireFormatNamesEachField() {
        String body = this.codec.encode(EVENT);

        assertThat(JsonFixtures.MAPPER.readValue(body, Map.class)).containsOnlyKeys("kind", "work", "sequence",
                "slice", "type", "producer", "recordedAt", "payload");
    }

    @Test
    void aBodyThatIsNotABoardEventCannotBeRead() {
        assertThatThrownBy(() -> this.codec.decode("not an event")).isInstanceOf(IllegalStateException.class)
            .hasMessage("Could not read a board event");
    }
}
