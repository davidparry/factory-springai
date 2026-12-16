package com.davidparry.factory.domain.readiness;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArchitectureBriefGuardTest {

    private final ArchitectureBriefGuard guard = new ArchitectureBriefGuard();

    @Test
    void aNarrativeIsKept() {
        ArchitectureBrief brief = new ArchitectureBrief("A modular monolith. billing and catalog are separate areas.");

        assertThat(this.guard.verify(brief)).isSameAs(brief);
    }

    @Test
    void aSurveyThatWroteNoNarrativeIsRefusedSoTheRetryIsToldWhy() {
        for (String narrative : new String[] { null, "", "  \n " }) {
            assertThatThrownBy(() -> this.guard.verify(new ArchitectureBrief(narrative)))
                    .isInstanceOf(StepFailureException.class)
                    .extracting(ex -> ((StepFailureException) ex).failure())
                    .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                            "the survey read an index of the checkout and wrote no narrative"));
        }
        assertThatThrownBy(() -> this.guard.verify(null)).isInstanceOf(NullPointerException.class);
    }
}
