package com.davidparry.factory.domain.memory;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ContextLineageTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    @Test
    void eachCopyKeepsTheProducerTimeAndOriginItHadInTheContextInOrder() {
        ContextEntry promoted = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 7,
                new EntryRef(new WorkId("REQ-1"), 4));
        ContextEntry written = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "human:ada", 9);

        ContextLineage lineage = ContextLineage.of(BILLING, List.of(promoted, written));

        assertThat(lineage.context()).isEqualTo("product:billing");
        assertThat(lineage.copies()).containsExactly(new ContextLineage.Copy("human:human", 7, "REQ-1", 4),
                new ContextLineage.Copy("human:ada", 9, null, 0));
        assertThat(lineage.copies().getFirst().origin()).contains(new EntryRef(new WorkId("REQ-1"), 4));
        assertThat(lineage.copies().getLast().origin()).isEmpty();
    }

    @Test
    void aLineageNamesItsContextAndNoCopiesAreNone() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextLineage(" ", List.of()))
                .withMessageContaining("context");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextLineage(null, List.of()));
        assertThat(new ContextLineage("product:billing", null).copies()).isEmpty();
    }
}
