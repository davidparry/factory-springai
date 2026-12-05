package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class StepFailureTest {

    /**
     * Each {@link StepFailure} class reports its own kind: {@code transient}, {@code conflict},
     * {@code semantic} or {@code fatal}.
     */
    @Test
    void eachClassNamesItsKind() {
        assertThat(new StepFailure.Transient("rate-limited", "").kind()).isEqualTo("transient");
        assertThat(new StepFailure.Conflict("board-moved", null).kind()).isEqualTo("conflict");
        assertThat(new StepFailure.Semantic("output-truncated", "").kind()).isEqualTo("semantic");
        assertThat(new StepFailure.Fatal("refused", "").kind()).isEqualTo("fatal");
    }

    /**
     * A {@link StepFailureException}'s message is the failure's kind and reason, with the detail in
     * brackets when there is one.
     */
    @Test
    void theExceptionMessageIsTheKindReasonAndDetail() {
        StepFailureException ex = new StepFailureException(new StepFailure.Fatal("context-budget", "too big"));

        assertThat(ex).hasMessage("fatal: context-budget (too big)");
        assertThat(new StepFailureException(new StepFailure.Conflict("board-moved", null)))
                .hasMessage("conflict: board-moved");
        assertThat(ex.failure().reason()).isEqualTo("context-budget");
    }

    @Test
    void aFailureNeedsAReason() {
        assertThatIllegalArgumentException().isThrownBy(() -> new StepFailure.Semantic(" ", "x"));
    }

    @Test
    void aFailureWithoutDetailHasAnEmptyOne() {
        assertThat(new StepFailure.Transient("rate-limited", null).detail()).isEmpty();
        assertThat(new StepFailure.Conflict("board-moved", null).detail()).isEmpty();
        assertThat(new StepFailure.Semantic("schema-invalid", null).detail()).isEmpty();
        assertThat(new StepFailure.Fatal("refused", null).detail()).isEmpty();
    }

    @Test
    void aStoredKindIsReadBackAsItsClassAndAnUnknownOneAsFatal() {
        for (StepFailure failure : new StepFailure[] { new StepFailure.Transient("rate-limited", "429"),
                new StepFailure.Conflict("board-moved", ""), new StepFailure.Semantic("schema-invalid", "no id"),
                new StepFailure.Fatal("refused", "") }) {
            assertThat(StepFailure.of(failure.kind(), failure.reason(), failure.detail())).isEqualTo(failure);
        }
        assertThat(StepFailure.of("retired-kind", "refused", "x")).isEqualTo(new StepFailure.Fatal("refused", "x"));
        assertThat(StepFailure.of(null, "refused", "x")).isEqualTo(new StepFailure.Fatal("refused", "x"));
    }
}
