package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ContextEntryTest {

    /** Refuses an entry with a blank type or producer, or one added before the epoch. */
    @Test
    void anEntryNeedsATypeAProducerAndATimeAfterTheEpoch() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextEntry(MemoryId.PRIOR_QA, " ", "Q? A", "human:human", 0))
                .withMessageContaining("type");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextEntry(MemoryId.PRIOR_QA, "String", "Q? A", " ", 0))
                .withMessageContaining("producer");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ContextEntry(MemoryId.PRIOR_QA, "String", "Q? A", "human:human", -1))
                .withMessageContaining("before the epoch");
    }

    @Test
    void anEntryNeverPrintsItsPayload() {
        ContextEntry entry = new ContextEntry(MemoryId.PRIOR_QA, "String", "confidential answer", "human:human", 0);

        assertThat(entry.toString()).contains("prior-qa").contains("human:human").doesNotContain("confidential");
    }
}
