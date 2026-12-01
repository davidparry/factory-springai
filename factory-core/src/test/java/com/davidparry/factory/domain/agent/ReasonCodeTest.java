package com.davidparry.factory.domain.agent;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReasonCodeTest {

    @Test
    void everyCodeReadsBackAsItsReason() {
        assertThat(ReasonCode.values()).allSatisfy(reason -> {
            assertThat(ReasonCode.of(reason.code())).contains(reason);
            assertThat(reason).hasToString(reason.code());
        });
    }

    @Test
    void codesAreLowerCaseWordsJoinedByHyphens() {
        assertThat(Arrays.stream(ReasonCode.values()).map(ReasonCode::code))
                .allMatch(code -> code.matches("[a-z]+(-[a-z]+)*"))
                .doesNotHaveDuplicates();
    }

    @Test
    void anHttpStatusOrACodeNoReasonSpellsReadsAsNone() {
        assertThat(ReasonCode.of("http-418")).isEmpty();
        assertThat(ReasonCode.of("RATE_LIMITED")).isEmpty();
        assertThat(ReasonCode.of(null)).isEmpty();
    }

    @Test
    void aFailureIsTheReasonItsCodeSpells() {
        StepFailure failure = new StepFailure.Transient(ReasonCode.RATE_LIMITED, "slow down");

        assertThat(failure.reason()).isEqualTo("rate-limited");
        assertThat(failure.is(ReasonCode.RATE_LIMITED)).isTrue();
        assertThat(failure.is(ReasonCode.TIMEOUT)).isFalse();
        assertThat(new StepFailure.Fatal("http-418", "").is(ReasonCode.UNEXPECTED)).isFalse();
    }
}
