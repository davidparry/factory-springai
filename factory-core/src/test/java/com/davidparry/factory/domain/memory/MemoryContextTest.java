package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class MemoryContextTest {

    private final MemoryContext context = new MemoryContext(new ContextId("product:billing"));

    @Test
    void aBindingNeedsANameAndBindingItAgainReplacesIt() {
        ContextEntry first = answer("Q: currency? A: USD");
        ContextEntry second = answer("Q: currency? A: EUR");

        this.context.bind(" currency ", first).bind("currency", second);

        assertThat(this.context.get("currency")).contains(second);
        assertThatIllegalArgumentException().isThrownBy(() -> this.context.bind(" ", first))
                .withMessageContaining("needs a name");
        assertThatIllegalArgumentException().isThrownBy(() -> this.context.bind(null, first))
                .withMessageContaining("needs a name");
    }

    @Test
    void aSliceWithNoEntriesHasNoLastEntry() {
        this.context.add(answer("Q: currency? A: EUR"));

        assertThat(this.context.last(MemoryId.DECISIONS)).isEmpty();
        assertThat(this.context.last(MemoryId.PRIOR_QA)).isPresent();
    }

    @Test
    void aContextPrintsItsShapeButNotItsEntries() {
        this.context.add(answer("confidential answer"));
        this.context.bind("currency", answer("confidential answer"));

        assertThat(this.context.toString()).contains("product:billing").contains("entries=1").contains("currency")
                .doesNotContain("confidential");
    }

    private static ContextEntry answer(String payload) {
        return new ContextEntry(MemoryId.PRIOR_QA, "String", payload, "human:human", 0);
    }
}
