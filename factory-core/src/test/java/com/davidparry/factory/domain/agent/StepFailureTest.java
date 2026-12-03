package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class StepFailureTest {

    /** Each {@link StepFailure} class reports its own kind: {@code transient}, {@code semantic} or {@code fatal}. */
    @Test
    void eachClassNamesItsKind() {
        assertThat(new StepFailure.Transient("rate-limited", "").kind()).isEqualTo("transient");
        assertThat(new StepFailure.Semantic("output-truncated", "").kind()).isEqualTo("semantic");
        assertThat(new StepFailure.Fatal("refused", "").kind()).isEqualTo("fatal");
    }

    @Test
    void aReasonCodeNamesTheReasonAndAMissingDetailIsEmpty() {
        assertThat(new StepFailure.Transient(ReasonCode.TRACEABILITY, null))
                .isEqualTo(new StepFailure.Transient(ReasonCode.TRACEABILITY.code(), ""));
        assertThat(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, null).is(ReasonCode.SCHEMA_INVALID)).isTrue();
        assertThat(new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET, "too big").is(ReasonCode.SCHEMA_INVALID)).isFalse();
    }

    @Test
    void aFailureNeedsAReason() {
        assertThatIllegalArgumentException().isThrownBy(() -> new StepFailure.Semantic(" ", "x"))
                .withMessage("A step failure needs a reason code");
        assertThatNullPointerException().isThrownBy(() -> new StepFailure.Fatal((String) null, "x"))
                .withMessage("reason");
    }

    @Test
    void aStoredKindIsReadBackAsItsClassAndAnUnknownOneAsFatal() {
        for (StepFailure failure : new StepFailure[] { new StepFailure.Transient("rate-limited", "429"),
                new StepFailure.Semantic("schema-invalid", "no id"), new StepFailure.Fatal("refused", "") }) {
            assertThat(StepFailure.of(failure.kind(), failure.reason(), failure.detail())).isEqualTo(failure);
        }
        assertThat(StepFailure.of("conflict", "board-moved", "")).as("a kind the factory no longer writes")
                .isEqualTo(new StepFailure.Fatal("board-moved", ""));
        assertThat(StepFailure.of(null, "refused", "x")).isEqualTo(new StepFailure.Fatal("refused", "x"));
    }
}
