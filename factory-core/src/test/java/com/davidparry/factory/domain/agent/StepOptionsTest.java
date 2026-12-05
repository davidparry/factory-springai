package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StepOptionsTest {

    @Test
    void optionsWithoutTryLimitsOrANoteLeaveTheStepToTheRetryPolicy() {
        StepOptions options = new StepOptions(null, " ");

        assertThat(options.tryLimits()).isEmpty();
        assertThat(options.note()).isNull();
        assertThat(options).isEqualTo(StepOptions.none());
        assertThat(options.counts(new StepFailure.Semantic("schema-invalid", ""))).isFalse();
    }

    @Test
    void aNoteIsTrimmedAndEachKindATryLimitCountsIsCountedOnce() {
        StepOptions options = new StepOptions(List.of(new TryLimit(1, 2, Set.of("semantic")),
                new TryLimit(2, 3, Set.of("semantic", "transient"))), "  cite a requirement  ");

        assertThat(options.note()).isEqualTo("cite a requirement");
        assertThat(options.counted(Map.of("semantic", 2, "transient", 1, "conflict", 4))).isEqualTo(3);
    }
}
