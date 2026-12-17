package com.davidparry.factory.domain.longterm;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ValidityTest {

    private static final Instant FROM = Instant.parse("2026-10-01T00:00:00Z");

    @Test
    void aValidityClosesOnceAndNeverBeforeItStarted() {
        Instant later = FROM.plus(Duration.ofDays(3));
        Validity open = Validity.since(FROM);

        assertThat(open.to()).isNull();
        assertThat(open.closedAt(later)).isEqualTo(new Validity(FROM, later));
        assertThat(open.closedAt(later).closedAt(later.plusSeconds(5))).isEqualTo(new Validity(FROM, later));
        assertThat(open.closedAt(FROM.minusSeconds(1))).isEqualTo(new Validity(FROM, FROM));
    }

    @Test
    void aValidityNeedsAStartAndCannotEndBeforeIt() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Validity(FROM, FROM.minusMillis(1)))
                .withMessage("A proposition cannot stop holding before it starts");
        assertThatNullPointerException().isThrownBy(() -> Validity.since(null));
        assertThatNullPointerException().isThrownBy(() -> Validity.since(FROM).closedAt(null));
    }
}
