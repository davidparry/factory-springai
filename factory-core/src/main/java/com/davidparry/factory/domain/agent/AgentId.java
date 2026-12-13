package com.davidparry.factory.domain.agent;

/**
 * Stable name of one task-specific agent.
 *
 * <p>The constants below are the factory workflow's known agents, plus the improvement workflow's
 * agents, which judge a finished pass and are not steps of the factory workflow. Each but
 * {@link #CLARIFICATION} has a pack under {@code agents/}; an id with no pack is missing from the
 * catalog. An improvement pack is loaded for the improvement worker and is not registered in the
 * factory catalog.
 */
public record AgentId(String value) {

    public static final AgentId READINESS = new AgentId("readiness");

    /**
     * Reads the repository's architecture before readiness refines the requirements, and records it
     * so a later run for the same repository reuses what has not changed.
     */
    public static final AgentId ARCHITECTURE_SURVEY = new AgentId("architecture.survey");

    /** Writes the spec catalog from a READY story. It is the step between readiness and design. */
    public static final AgentId REQUIREMENTS_CATALOG = new AgentId("requirements.catalog");

    public static final AgentId CLARIFICATION = new AgentId("clarification");

    public static final AgentId DESIGN_COMPONENTS = new AgentId("design.components");

    public static final AgentId DESIGN_RISKS = new AgentId("design.risks");

    public static final AgentId DESIGN_TASK_PLAN = new AgentId("design.task-plan");

    public static final AgentId TRACEABILITY = new AgentId("traceability");

    /**
     * Surveys the application the run points at and writes the technical design after the
     * requirements are traced. It is the last step of a run.
     */
    public static final AgentId DESIGN_TECHNICAL = new AgentId("design.technical");

    /** Chooses which overflowing memory goes into another agent's prompt. */
    public static final AgentId MEMORY_SELECTOR = new AgentId("memory-selector");

    /** Names the agent that failed and the kind of change. It is not a step of the factory workflow. */
    public static final AgentId IMPROVEMENT_TRIAGE = new AgentId("improvement.triage");

    /** Writes the allowlisted file triage named. It is not a step of the factory workflow. */
    public static final AgentId IMPROVEMENT_DRAFT = new AgentId("improvement.draft");

    /** Accepts or rejects that draft. It is not a step of the factory workflow. */
    public static final AgentId IMPROVEMENT_REVIEW = new AgentId("improvement.review");

    public AgentId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("An agent needs an id");
        }
        value = value.trim();
    }

    /** An improvement-workflow agent. The factory catalog does not compose it. */
    public boolean improvement() {
        return this.value.startsWith("improvement.");
    }

    @Override
    public String toString() {
        return this.value;
    }
}
