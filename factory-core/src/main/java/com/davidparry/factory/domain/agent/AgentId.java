package com.davidparry.factory.domain.agent;

/**
 * Stable name of one task-specific agent.
 *
 * <p>The constants below are the factory run's steps, plus the improvement workflow's agents, which
 * judge a finished pass and are not steps of a run. Each has a pack under {@code agents/} and a
 * prompt under {@code prompts/}.
 */
public record AgentId(String value) {

    public static final AgentId READINESS = new AgentId("readiness");

    public static final AgentId DESIGN_COMPONENTS = new AgentId("design.components");

    public static final AgentId DESIGN_RISKS = new AgentId("design.risks");

    public static final AgentId DESIGN_TASK_PLAN = new AgentId("design.task-plan");

    public static final AgentId TRACEABILITY = new AgentId("traceability");

    /** Reads the application the run points at and writes the technical design. */
    public static final AgentId DESIGN_TECHNICAL = new AgentId("design.technical");

    /** Names the agent that failed and the kind of change. It is not a step of a run. */
    public static final AgentId IMPROVEMENT_TRIAGE = new AgentId("improvement.triage");

    /** Writes the allowlisted file triage named. It is not a step of a run. */
    public static final AgentId IMPROVEMENT_DRAFT = new AgentId("improvement.draft");

    /** Accepts or rejects that draft. It is not a step of a run. */
    public static final AgentId IMPROVEMENT_REVIEW = new AgentId("improvement.review");

    public AgentId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("An agent needs an id");
        }
        value = value.trim();
    }

    /** An improvement-workflow agent, which no run's step is. */
    public boolean improvement() {
        return this.value.startsWith("improvement.");
    }

    @Override
    public String toString() {
        return this.value;
    }
}
