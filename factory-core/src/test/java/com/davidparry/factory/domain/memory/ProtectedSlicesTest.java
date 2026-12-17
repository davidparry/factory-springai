package com.davidparry.factory.domain.memory;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ProtectedSlices.Category;

import static org.assertj.core.api.Assertions.assertThat;

class ProtectedSlicesTest {

    @Test
    void everySliceTheFactoryNamesHasACategory() {
        List<MemoryId> named = Arrays.stream(MemoryId.class.getDeclaredFields())
                .filter(field -> Modifier.isStatic(field.getModifiers()) && field.getType() == MemoryId.class)
                .map(ProtectedSlicesTest::value)
                .toList();

        assertThat(ProtectedSlices.listed()).containsExactlyInAnyOrderElementsOf(named);
    }

    @Test
    void onlyThePriorAnswersAreAdvisory() {
        assertThat(ProtectedSlices.listed().stream().filter(ProtectedSlices::projectable))
                .containsExactly(MemoryId.PRIOR_QA);
    }

    @Test
    void whatARunResumesRoutesAndIsGovernedFromIsExecutionControl() {
        assertThat(List.of(MemoryId.ATTEMPTS, MemoryId.RUN_STATUS, MemoryId.GOVERNANCE, MemoryId.HUMAN_REQUESTS,
                MemoryId.HUMAN_DECISIONS, MemoryId.CHECKPOINTS, MemoryId.PASS_LEASES, MemoryId.PENDING_EVALUATION,
                MemoryId.SESSIONS, MemoryId.SESSION_VIEW, MemoryId.MEMORY_JOBS))
                .allSatisfy(slice -> assertThat(ProtectedSlices.categoryOf(slice)).as(slice.value())
                        .isEqualTo(Category.EXECUTION_CONTROL));
        assertThat(ProtectedSlices.categoryOf(MemoryId.DECISIONS)).isEqualTo(Category.REQUIRED_TASK_EVIDENCE);
    }

    @Test
    void aSliceNoOneListedCountsAsRequiredEvidence() {
        assertThat(ProtectedSlices.categoryOf(new MemoryId("team-notes"))).isEqualTo(Category.REQUIRED_TASK_EVIDENCE);
        assertThat(ProtectedSlices.projectable(new MemoryId("team-notes"))).isFalse();
    }

    private static MemoryId value(Field field) {
        try {
            return (MemoryId) field.get(null);
        }
        catch (IllegalAccessException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
