package com.davidparry.factory.domain.run;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.EntryRef;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class CopyPolicyTest {

    private static final EntryRef ORIGIN = new EntryRef(new WorkId("REQ-0"), 4);

    private static final ContextEntry ANSWER = entry("Q: currency? A: EUR", "human:alex", ORIGIN);

    @Test
    void everyEntryCopiesEachContextWholeWhateverTheOthersHold() {
        List<ContextEntry> entries = List.of(ANSWER, entry("Q: scope? A: invoices", "human:ada", null));

        assertThat(CopyPolicy.everyEntry().copies(entries, List.of(ANSWER))).isEqualTo(entries);
    }

    /**
     * An entry is held already when an earlier one says the same, whoever wrote it, or was made from
     * the same board entry, even corrected since; what is left is copied once.
     */
    @Test
    void onceCopiesAnEntryFromTheFirstContextThatHoldsItAndNoneTwice() {
        ContextEntry sameText = entry("Q: currency? A: EUR", "human:ada", null);
        ContextEntry corrected = entry("Q: currency? A: USD", "human:admin", ORIGIN);
        ContextEntry otherOrigin = entry("Q: scope? A: invoices", "human:alex", new EntryRef(new WorkId("REQ-0"), 5));
        ContextEntry typed = entry("Q: retention? A: 90 days", "human:admin", null);
        ContextEntry last = entry("Q: owner? A: ops", "human:admin", null);

        assertThat(CopyPolicy.once().copies(List.of(sameText, corrected, otherOrigin, typed, typed, last),
                List.of(ANSWER))).containsExactly(otherOrigin, typed, last);
    }

    private static ContextEntry entry(String payload, String producer, EntryRef origin) {
        return new ContextEntry(MemoryId.PRIOR_QA, "String", payload, producer, 7, origin);
    }
}
