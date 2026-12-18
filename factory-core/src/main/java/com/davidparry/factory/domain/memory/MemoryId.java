package com.davidparry.factory.domain.memory;

/**
 * Named slice of memory an agent pack may draw from or write to.
 *
 * <p>The pack lists these by string ({@code requirements}, {@code prior-qa}, {@code decisions}).
 */
public record MemoryId(String value) {

    public static final MemoryId REQUIREMENTS = new MemoryId("requirements");

    public static final MemoryId PRIOR_QA = new MemoryId("prior-qa");

    public static final MemoryId DECISIONS = new MemoryId("decisions");

    /** The application survey the technical design reads. Written by the run, not by a pack. */
    public static final MemoryId SURVEY = new MemoryId("survey");

    /** The technical design narrative, so a later read can fetch it. */
    public static final MemoryId TECHNICAL_DESIGN = new MemoryId("technical-design");

    /**
     * The asks the catalog step recorded in the spec catalogs, one line per checkout, its repository
     * then the ask's id, so the confirmation before design finds them after a restart. Written by the
     * run, not by a pack; the newest entry wins.
     */
    public static final MemoryId ASKS = new MemoryId("asks");

    /**
     * The name and version of the spec server that wrote the catalog, so the run names the code that
     * judged it. Written by the run, not by a pack; the newest entry wins.
     */
    public static final MemoryId SPEC_RELEASE = new MemoryId("spec-release");

    /**
     * How each checkout builds and tests, as the spec server's {@code project_inspect} read it: its
     * units, their frameworks and their gaps. Written by the run, not by a pack; the newest entry wins.
     */
    public static final MemoryId PROJECT = new MemoryId("project");

    /**
     * Each test run the factory started in a checkout: the baseline before setup, the build after it,
     * and the run that has to be RED. Written by the run, not by a pack.
     */
    public static final MemoryId TEST_RUNS = new MemoryId("test-runs");

    /** The application locator, written once at the first start. */
    public static final MemoryId APPLICATION = new MemoryId("application");

    /** One entry per attempt at a step, written by the runtime rather than by a pack. */
    public static final MemoryId ATTEMPTS = new MemoryId("attempts");

    /** The run's status; the newest entry wins. */
    public static final MemoryId RUN_STATUS = new MemoryId("run-status");

    /** Who owns the run and its risk tier. Written once, at the first start; the newest entry wins. */
    public static final MemoryId GOVERNANCE = new MemoryId("governance");

    /** What the run asked a person, and the link each request is answered through. */
    public static final MemoryId HUMAN_REQUESTS = new MemoryId("human-requests");

    /** What a person decided on each request, written by the person's answer. */
    public static final MemoryId HUMAN_DECISIONS = new MemoryId("human-decisions");

    /** Who overruled the screen on the work, and when. Written by the admin API, not by a pack. */
    public static final MemoryId OVERRIDES = new MemoryId("overrides");

    /**
     * Where the run's engine stopped, so it resumes there; the newest entry wins. Written by the
     * engine rather than by a pack, and kept out of board events, the admin views and compaction.
     */
    public static final MemoryId CHECKPOINTS = new MemoryId("checkpoints");

    /**
     * Which instance holds a work's turn to run a pass, and until when; the newest entry wins. Kept on
     * the work's own lease board rather than its run's, written by the run driver, and kept out of
     * board events.
     */
    public static final MemoryId PASS_LEASES = new MemoryId("pass-leases");

    /**
     * One entry per work whose run waits for answers, on the factory's own pending-evaluation work,
     * hidden when the run moves on. Written by the factory rather than by a pack, and kept out of
     * board events.
     */
    public static final MemoryId PENDING_EVALUATION = new MemoryId("pending-evaluation");

    /**
     * One entry per requirements session, on the factory's own sessions work: the work id and the
     * poster's client id when one is bound. Written by the factory rather than by a pack, and kept
     * out of board events and compaction.
     */
    public static final MemoryId SESSIONS = new MemoryId("sessions");

    /**
     * Each {@link SessionProjection} of an advisory slice, which prompts read in place of the slice's
     * entries up to the board head it covers; the newest projection of a slice wins. Written by the
     * session projector rather than by a pack.
     */
    public static final MemoryId SESSION_VIEW = new MemoryId("session-view");

    /** What each agent call's memory held, written with the attempt it served rather than by a pack. */
    public static final MemoryId MEMORY_PACKS = new MemoryId("memory-packs");

    /** Memory work a run left to do when it ended, and a marker for each piece that was done. */
    public static final MemoryId MEMORY_JOBS = new MemoryId("memory-jobs");

    /** Where each entry a memory context copied onto the board came from, written with the copies. */
    public static final MemoryId CONTEXT_LINEAGE = new MemoryId("context-lineage");

    public MemoryId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A memory slice needs an id");
        }
        value = value.trim();
    }

    @Override
    public String toString() {
        return this.value;
    }
}
