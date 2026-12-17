package com.davidparry.factory.domain.memory;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SessionProjectionTest {

    @Test
    void aProjectionCoversAHeadOfAtLeastZero() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SessionProjection("prior-qa", -1, 1, List.of(), List.of(), List.of(), "", "d"))
                .withMessage("A projection covers a head of at least 0, not -1");
    }

    @Test
    void aProjectionReadWithoutItsListsOrNarrativeHoldsNone() {
        SessionProjection projection = new SessionProjection("prior-qa", 0, 1, null, null, null, null, "d");

        assertThat(projection.ledger()).isEmpty();
        assertThat(projection.open()).isEmpty();
        assertThat(projection.kept()).isEmpty();
        assertThat(projection.narrative()).isEmpty();
        assertThat(projection.shown()).isEmpty();
        assertThat(new SessionProjection.Settled("qa:a", 3, null).replaced()).isEmpty();
    }

    @Test
    void aLongSubjectIsCutToAReadableLength() {
        String subject = "qa:" + "x".repeat(SessionProjection.SUBJECT_LENGTH);

        assertThat(new SessionProjection.Settled(subject, 3, List.of()).subject())
                .isEqualTo(subject.substring(0, SessionProjection.SUBJECT_LENGTH));
        assertThat(new SessionProjection.Open(subject, 4).subject()).hasSize(SessionProjection.SUBJECT_LENGTH);
        assertThat(new SessionProjection.Open("qa:a", 4).subject()).isEqualTo("qa:a");
    }
}
