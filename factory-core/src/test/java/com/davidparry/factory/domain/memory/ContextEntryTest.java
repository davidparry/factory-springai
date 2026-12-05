package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ContextEntryTest {

    /** Refuses an entry with a missing or blank type or producer, or one added before the epoch. */
    @Test
    void anEntryNeedsATypeAProducerAndATimeAfterTheEpoch() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextEntry(MemoryId.PRIOR_QA, " ", "Q? A", "human:human", 0))
                .withMessageContaining("type");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextEntry(MemoryId.PRIOR_QA, null, "Q? A", "human:human", 0))
                .withMessageContaining("type");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextEntry(MemoryId.PRIOR_QA, "String", "Q? A", " ", 0))
                .withMessageContaining("producer");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextEntry(MemoryId.PRIOR_QA, "String", "Q? A", null, 0))
                .withMessageContaining("producer");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextEntry(MemoryId.PRIOR_QA, "String", "Q? A", "human:human", -1))
                .withMessageContaining("before the epoch");
    }

    @Test
    void theSameContentIsTheSameSliceTypeAndPayloadWhoeverWroteItAndWhen() {
        ContextEntry entry = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q? A", "human:human", 0);

        assertThat(entry.sameContentAs(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q? A", "agent:readiness", 9)))
                .isTrue();
        assertThat(entry.sameContentAs(new ContextEntry(MemoryId.DECISIONS, "String", "Q? A", "human:human", 0)))
                .isFalse();
        assertThat(entry.sameContentAs(new ContextEntry(MemoryId.PRIOR_QA, "Answer", "Q? A", "human:human", 0)))
                .isFalse();
        assertThat(entry.sameContentAs(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q? B", "human:human", 0)))
                .isFalse();
    }

    @Test
    void anEntryNeverPrintsItsPayload() {
        ContextEntry entry = new ContextEntry(MemoryId.PRIOR_QA, "String", "confidential answer", "human:human", 0);

        assertThat(entry.toString()).contains("prior-qa").contains("human:human").doesNotContain("confidential");
    }
}
