package com.davidparry.factory.adapter.events;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoardEventTest {

    private static final Instant AT = Instant.parse("2026-11-23T12:00:00Z");

    private static final MemoryEntry ENTRY = new MemoryEntry(new WorkId("REQ-1"), 4, MemoryId.PRIOR_QA, "qa",
            "Must charge in EUR.", Producer.agent("readiness"), AT, false);

    private final BoardEventCodec codec = new BoardEventCodec(JsonFixtures.MAPPER);

    /**
     * An entry appended without asking for the payload becomes an {@code APPENDED} event with the
     * entry's work, sequence, slice, type, producer and time, and no payload.
     */
    @Test
    void anAppendedEntryNamesTheWorkEntryAndProducerButNotThePayload() {
        BoardEvent event = BoardEvent.appended(ENTRY, false);

        assertThat(event).isEqualTo(new BoardEvent(BoardEvent.Kind.APPENDED, "REQ-1", 4, "prior-qa", "qa",
                "agent:readiness", AT, null));
    }

    @Test
    void thePayloadIsCarriedOnlyWhenAskedFor() {
        assertThat(BoardEvent.appended(ENTRY, true).payload()).isEqualTo("Must charge in EUR.");
    }

    @Test
    void aHiddenEntryCarriesNoPayload() {
        BoardEvent event = BoardEvent.hidden(ENTRY.asHidden());

        assertThat(event.kind()).isEqualTo(BoardEvent.Kind.HIDDEN);
        assertThat(event.sequence()).isEqualTo(4);
        assertThat(event.payload()).isNull();
    }

    @Test
    void theTextFormLeavesThePayloadOut() {
        assertThat(BoardEvent.appended(ENTRY, true).toString()).contains("REQ-1", "prior-qa", "agent:readiness")
            .doesNotContain("EUR");
    }

    @Test
    void everyFieldButThePayloadIsRequired() {
        assertThatThrownBy(() -> new BoardEvent(null, "REQ-1", 1, "prior-qa", "qa", "agent:readiness", AT, null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("kind");
        assertThatThrownBy(
                () -> new BoardEvent(BoardEvent.Kind.APPENDED, "REQ-1", 1, "prior-qa", "qa", "agent:readiness", null,
                        null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("recordedAt");
    }

    /** {@link BoardEventCodec} reads back an event equal to the one it wrote, payload included. */
    @Test
    void anEventSurvivesTheWireExactly() {
        BoardEvent event = BoardEvent.appended(ENTRY, true);

        assertThat(this.codec.decode(this.codec.encode(event))).isEqualTo(event);
    }

    @Test
    void theWireFormatNamesEachField() {
        String body = this.codec.encode(BoardEvent.appended(ENTRY, false));

        assertThat(JsonFixtures.MAPPER.readValue(body, Map.class)).containsOnlyKeys("kind", "work", "sequence",
                "slice", "type", "producer", "recordedAt", "payload");
    }

    @Test
    void aBodyThatIsNotABoardEventCannotBeRead() {
        assertThatThrownBy(() -> this.codec.decode("not an event")).isInstanceOf(IllegalStateException.class)
            .hasMessage("Could not read a board event");
    }
}
