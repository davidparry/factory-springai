package com.davidparry.factory.domain.memory;

import java.util.List;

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
        assertThat(this.context.bindings()).containsEntry("currency", second);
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

    /**
     * Positions name the entries as they were: a correction keeps its entry's place and origin and is
     * the editor's, a revocation removes its entry, and additions follow the rest.
     */
    @Test
    void editsNameTheEntriesAsTheyWereAndAreTheEditorsKeepingTheBindings() {
        EntryRef origin = new EntryRef(new WorkId("REQ-0"), 4);
        ContextEntry kept = answer("Q: owner? A: ops");
        this.context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "agent:readiness", 1,
                origin));
        this.context.add(answer("Q: scope? A: invoices"));
        this.context.add(kept);
        this.context.bind("owner", kept);

        MemoryContext edited = this.context.edited(List.of(new ContextEdit.Add(MemoryId.DECISIONS, "String", "use EUR"),
                new ContextEdit.Revoke(1), new ContextEdit.Correct(0, "Q: currency? A: USD")), Producer.human(), 9);

        assertThat(edited.entries()).containsExactly(
                new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: USD", "human:human", 9, origin), kept,
                new ContextEntry(MemoryId.DECISIONS, "String", "use EUR", "human:human", 9));
        assertThat(edited.get("owner")).contains(kept);
        assertThat(this.context.entries()).as("the context edited is left as it was").hasSize(3);
    }

    @Test
    void anEditToNoEntryTwoEditsToOneAndAnAdditionItHoldsAreRefused() {
        this.context.add(answer("Q: currency? A: EUR"));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> this.context.edited(List.of(new ContextEdit.Revoke(1)), Producer.human(), 9))
                .withMessage("Context product:billing holds no entry at position 1");
        assertThatIllegalArgumentException().isThrownBy(() -> this.context.edited(
                List.of(new ContextEdit.Correct(0, "Q: currency? A: USD"), new ContextEdit.Revoke(0)), Producer.human(),
                9)).withMessage("Two edits name the entry at position 0 of context product:billing");
        assertThatIllegalArgumentException().isThrownBy(() -> this.context.edited(
                List.of(new ContextEdit.Add(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR")), Producer.human(), 9))
                .withMessage("Context product:billing already holds an entry that says that");
    }

    /** Any change to an entry or a binding changes the version, and the order bindings were made in does not. */
    @Test
    void theVersionChangesWithWhatTheContextHolds() {
        this.context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 1,
                new EntryRef(new WorkId("REQ-0"), 4)));
        this.context.bind("a", answer("first")).bind("b", answer("second"));
        MemoryContext same = new MemoryContext(new ContextId("product:billing"));
        same.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 1,
                new EntryRef(new WorkId("REQ-0"), 4)));
        same.bind("b", answer("second")).bind("a", answer("first"));
        String version = this.context.version();

        assertThat(version).hasSize(64).isEqualTo(same.version()).isEqualTo(this.context.copy().version());
        assertThat(this.context.edited(List.of(new ContextEdit.Correct(0, "Q: currency? A: USD")), Producer.human(), 1)
                .version()).isNotEqualTo(version);
        assertThat(this.context.replaceEntries(List.of(answer("Q: currency? A: EUR"))).version()).isNotEqualTo(version);
        assertThat(this.context.copy().bind("a", answer("changed")).version()).isNotEqualTo(version);
        assertThat(new MemoryContext(new ContextId("product:billing")).version()).isNotEqualTo(version);
    }

    @Test
    void anEditSaysWhatItChangesWhereAndRefusesWhatItCannotSay() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextEdit.Add(MemoryId.PRIOR_QA, " ", "x"))
                .withMessage("An added entry needs a type");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextEdit.Add(MemoryId.PRIOR_QA, null, "x"))
                .withMessage("An added entry needs a type");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextEdit.Add(MemoryId.PRIOR_QA, "String", " "))
                .withMessage("An added entry needs a payload");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextEdit.Correct(0, null))
                .withMessage("A correction needs a payload");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextEdit.Correct(-1, "x"))
                .withMessage("An entry's position is zero or more, not -1");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextEdit.Revoke(-2))
                .withMessage("An entry's position is zero or more, not -2");
        assertThat(new ContextEdit.Revoke(0).position()).isZero();
    }

    private static ContextEntry answer(String payload) {
        return new ContextEntry(MemoryId.PRIOR_QA, "String", payload, "human:human", 0);
    }
}
