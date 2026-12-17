package com.davidparry.factory.domain.memory;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class EntryRefTest {

    @Test
    void aBoardEntryIsNamedByItsWorkAndSequence() {
        MemoryEntry entry = new MemoryEntry(new WorkId("REQ-1"), 3, MemoryId.PRIOR_QA, "String", "Q? A",
                Producer.human(), Instant.EPOCH, false);

        assertThat(EntryRef.of(entry)).isEqualTo(new EntryRef(new WorkId("REQ-1"), 3));
        assertThat(EntryRef.of(entry)).hasToString("REQ-1#3");
    }

    @Test
    void aSequenceStartsAtOneAndAWorkIsRequired() {
        assertThatIllegalArgumentException().isThrownBy(() -> new EntryRef(new WorkId("REQ-1"), 0))
                .withMessageContaining("starts at 1");
        assertThatNullPointerException().isThrownBy(() -> new EntryRef(null, 1));
    }
}
