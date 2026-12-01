package com.davidparry.factory.domain.readiness;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReadinessGuardTest {

    private final ReadinessGuard guard = new ReadinessGuard();

    @Test
    void readyWithACitationPassesThrough() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"),
                "cited");
        assertThat(this.guard.verify(verdict)).isEqualTo(verdict);
    }

    @Test
    void readyWithoutACitationIsDowngraded() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of(),
                "looks fine");
        ReadinessVerdict verified = this.guard.verify(verdict);
        assertThat(verified.status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(verified.missing()).contains("cited acceptance criterion");
        assertThat(verified.criteriaChecklist()).isEmpty();
    }

    @Test
    void needsClarificationIsLeftAlone() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4, List.of("scope"),
                List.of(), "vague");
        assertThat(this.guard.verify(verdict)).isEqualTo(verdict);
    }

    @Test
    void aVerdictWithoutAStatusIsLeftForThePolicy() {
        ReadinessVerdict verdict = new ReadinessVerdict(null, 0.4, List.of(), List.of(), "no status");
        assertThat(this.guard.verify(verdict)).isEqualTo(verdict);
    }
}
