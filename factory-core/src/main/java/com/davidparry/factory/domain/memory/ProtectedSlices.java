package com.davidparry.factory.domain.memory;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * What each board slice holds, which decides whether a prompt may read a projection of it in place
 * of its entries. Execution control is what a run resumes, routes and is governed from; required
 * task evidence is what a step's answer has to rest on, word for word; advisory memory helps a step
 * and may be projected. Only an advisory slice may be compacted or projected. A slice not listed
 * here, such as one a new pack names, counts as required task evidence until it is listed.
 */
public final class ProtectedSlices {

    /** What a slice holds, from the most protected. */
    public enum Category {
        EXECUTION_CONTROL, REQUIRED_TASK_EVIDENCE, ADVISORY
    }

    private static final Map<MemoryId, Category> CATEGORIES = Map.ofEntries(
            Map.entry(MemoryId.ATTEMPTS, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.RUN_STATUS, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.GOVERNANCE, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.HUMAN_REQUESTS, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.HUMAN_DECISIONS, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.OVERRIDES, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.CHECKPOINTS, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.PASS_LEASES, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.PENDING_EVALUATION, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.SESSIONS, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.SESSION_VIEW, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.MEMORY_PACKS, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.MEMORY_JOBS, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.CONTEXT_LINEAGE, Category.EXECUTION_CONTROL),
            Map.entry(MemoryId.REQUIREMENTS, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.DECISIONS, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.SURVEY, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.TECHNICAL_DESIGN, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.ASKS, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.SPEC_RELEASE, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.PROJECT, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.TEST_RUNS, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.APPLICATION, Category.REQUIRED_TASK_EVIDENCE),
            Map.entry(MemoryId.PRIOR_QA, Category.ADVISORY));

    private ProtectedSlices() {
    }

    /** What {@code slice} holds; required task evidence for a slice not listed. */
    public static Category categoryOf(MemoryId slice) {
        return CATEGORIES.getOrDefault(Objects.requireNonNull(slice, "slice"), Category.REQUIRED_TASK_EVIDENCE);
    }

    /** Whether a projection may stand in for {@code slice}'s entries: only an advisory slice's may. */
    public static boolean projectable(MemoryId slice) {
        return categoryOf(slice) == Category.ADVISORY;
    }

    /** The slices given a category here; every other slice is required task evidence. */
    public static Set<MemoryId> listed() {
        return CATEGORIES.keySet();
    }
}
