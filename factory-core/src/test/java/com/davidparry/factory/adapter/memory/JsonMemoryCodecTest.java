package com.davidparry.factory.adapter.memory;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class JsonMemoryCodecTest {

    /** Jackson 3's defaults sort keys and write enums with toString, as Boot's mapper does. */
    private final JsonMemoryCodec codec = new JsonMemoryCodec(JsonMapper.builder().build());

    @Test
    void aPayloadKeepsDeclarationOrderAndEnumNamesWhateverTheMapperDefaultsTo() {
        Note note = new Note("last", Tone.CALM, 1);

        MemoryEntry entry = stored(this.codec.entry(MemoryId.DECISIONS, note));

        assertThat(entry.payload()).isEqualTo("{\"zeta\":\"last\",\"tone\":\"CALM\",\"alpha\":1}");
        assertThat(this.codec.decode(entry, Note.class)).isEqualTo(note);
    }

    @Test
    void aReadinessVerdictRoundTrips() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.READY, 0.91, List.of(), List.of("AC-1"),
                "cited");

        MemoryEntry entry = stored(this.codec.entry(MemoryId.DECISIONS, verdict));

        assertThat(entry.type()).isEqualTo("ReadinessVerdict");
        assertThat(entry.payload()).startsWith("{").contains("\"status\":\"READY\"");
        assertThat(this.codec.decode(entry, ReadinessVerdict.class)).isEqualTo(verdict);
    }

    @Test
    void aRunStateIsStoredAsItsComponentsAlone() {
        RunState waiting = new RunState(RunStatus.WAITING, RunState.AWAITING_ANSWERS, null, List.of(), 1, 2, 3, 1);

        MemoryEntry entry = stored(this.codec.entry(MemoryId.RUN_STATUS, waiting));

        assertThat(entry.payload()).doesNotContain("awaitingAnswers");
        assertThat(this.codec.decode(entry, RunState.class)).isEqualTo(waiting);
    }

    @Test
    void aRunStateStoredBeforeRunsCouldPublishReadsAsPublishingNowhereInParticular() {
        MemoryEntry entry = stored(new NewEntry(MemoryId.RUN_STATUS, "RunState",
                "{\"status\":\"WAITING\",\"reason\":\"awaiting-answers\",\"contexts\":[\"factory\"],"
                        + "\"startedAtMillis\":2,\"updatedAtMillis\":3,\"tokensSpent\":4,\"stepsRun\":1}"));

        RunState state = this.codec.decode(entry, RunState.class);

        assertThat(state).isEqualTo(new RunState(RunStatus.WAITING, RunState.AWAITING_ANSWERS, null,
                List.of("factory"), 2, 3, 4, 1));
        assertThat(state.publishTo()).isEmpty();
    }

    @Test
    void aStatusWrittenInAnyCaseStillReads() {
        MemoryEntry entry = stored(new NewEntry(MemoryId.DECISIONS, "ReadinessVerdict",
                "{\"status\":\"Needs_Clarification\",\"confidence\":0.4,\"missing\":[\"scope\"]}"));

        assertThat(this.codec.decode(entry, ReadinessVerdict.class).status())
                .isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
    }

    @Test
    void textIsStoredAsItIs() {
        NewEntry entry = this.codec.entry(MemoryId.REQUIREMENTS, "Must do X.");

        assertThat(entry.type()).isEqualTo("String");
        assertThat(entry.payload()).isEqualTo("Must do X.");
        assertThat(this.codec.decode(stored(entry), String.class)).isEqualTo("Must do X.");
    }

    @Test
    void decodingAsTheWrongTypeFailsWithoutQuotingThePayload() {
        MemoryEntry entry = stored(this.codec.entry(MemoryId.REQUIREMENTS, "confidential requirement"));

        assertThatIllegalArgumentException().isThrownBy(() -> this.codec.decode(entry, ReadinessVerdict.class))
                .withMessageContaining("is a String, not a ReadinessVerdict")
                .withMessageNotContaining("confidential");
    }

    @Test
    void anUnreadablePayloadFailsWithoutQuotingIt() {
        MemoryEntry entry = stored(new NewEntry(MemoryId.DECISIONS, "ReadinessVerdict", "confidential, not JSON"));

        assertThatIllegalStateException().isThrownBy(() -> this.codec.decode(entry, ReadinessVerdict.class))
                .withMessageContaining("not a readable ReadinessVerdict")
                .withMessageNotContaining("confidential");
    }

    @Test
    void aValueJsonCannotRepresentFailsToEncode() {
        assertThatIllegalStateException().isThrownBy(() -> this.codec.encode(new Object()))
                .withMessageContaining("Object");
    }

    private static MemoryEntry stored(NewEntry entry) {
        return new MemoryEntry(new WorkId("work-1"), 1, entry.slice(), entry.type(), entry.payload(),
                Producer.agent("readiness"), Instant.EPOCH, false);
    }

    enum Tone {
        CALM;

        @Override
        public String toString() {
            return "calm, mostly";
        }
    }

    record Note(String zeta, Tone tone, int alpha) {
    }
}
