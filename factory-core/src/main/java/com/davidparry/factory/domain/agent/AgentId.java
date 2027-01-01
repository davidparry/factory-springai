package com.davidparry.factory.domain.agent;

/**
 * Stable name of one task-specific agent.
 *
 * <p>The constants below are the factory workflow's known agents, plus the improvement workflow's
 * agents, which judge a finished pass and are not steps of the factory workflow.
 * {@link #CLARIFICATION} and {@link #BUILD_CHECK} are workflow steps without a model pack. An
 * improvement pack is loaded for the improvement worker and is not registered in the factory catalog.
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
     * Reads the component draft and the task plan against the requirements and the code that is
     * there, after traceability, and sends the components or the task plan back with what to change.
     */
    public static final AgentId ARCHITECTURE_DESIGN_REVIEW = new AgentId("architecture.design-review");

    /**
     * Surveys the application the run points at and writes the technical design after the design
     * review approves the components and the task plan. It is the last design step.
     */
    public static final AgentId DESIGN_TECHNICAL = new AgentId("design.technical");

    /**
     * Chooses the recipe that adds JUnit or Cucumber to each unit of a checkout that lacks them. The
     * factory inspects the checkout first, and records the step's success without a model when every
     * unit already runs both.
     */
    public static final AgentId TESTS_SETUP = new AgentId("tests.setup");

    /** Writes a Cucumber scenario for each acceptance criterion of the requirements this run wrote. */
    public static final AgentId TESTS_SCENARIOS = new AgentId("tests.scenarios");

    /**
     * Writes the step definitions, the unit tests, and the throwing production stubs and methods that
     * make every scenario and test fail until the production code exists.
     */
    public static final AgentId TESTS_UNIT = new AgentId("tests.unit");

    /** Judges observed RED evidence inside the unit step using the decision model. */
    public static final AgentId TESTS_RED_REVIEW = new AgentId("tests.red-review");

    /**
     * Reads the scenarios, the unit tests, the stubs and the methods against the requirements, the
     * technical design and the code that is there, and sends the scenarios or the unit tests back with
     * what to change. Its approval opens implementation, not completion.
     */
    public static final AgentId ARCHITECTURE_REVIEW = new AgentId("architecture.review");

    /** Proposes scoped production changes or identifies the artifact blocking implementation. */
    public static final AgentId DEVELOPMENT_IMPLEMENT = new AgentId("development.implement");

    /** Independently judges the applied change against the confirmed requirements and RED tests. */
    public static final AgentId DEVELOPMENT_VALIDATE = new AgentId("development.validate");

    /** Runs the fixed build and verifies that the reviewed RED tests now pass. No model is used. */
    public static final AgentId BUILD_CHECK = new AgentId("build.check");

    /** Reviews the applied change and its build evidence against the approved design. */
    public static final AgentId ARCHITECTURE_DELIVERY_REVIEW = new AgentId("architecture.delivery-review");

    /** Scores one output against its pack's rubric, inside that output's attempt. */
    public static final AgentId QUALITY_JUDGE = new AgentId("quality.judge");

    /** Assesses security at each checkpoint of an assured run, and on its own for an admin. */
    public static final AgentId SECURITY_REVIEW = new AgentId("security.review");

    /** Scores the proposed design alternatives; code then selects one. */
    public static final AgentId ARCHITECTURE_SELECT = new AgentId("architecture.select");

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

    /** Every agent the factory names. */
    public static java.util.stream.Stream<AgentId> ids() {
        return java.util.stream.Stream.of(READINESS, ARCHITECTURE_SURVEY, REQUIREMENTS_CATALOG, CLARIFICATION,
                DESIGN_COMPONENTS, DESIGN_RISKS, DESIGN_TASK_PLAN, TRACEABILITY, ARCHITECTURE_DESIGN_REVIEW,
                DESIGN_TECHNICAL, TESTS_SETUP, TESTS_SCENARIOS, TESTS_UNIT, TESTS_RED_REVIEW, ARCHITECTURE_REVIEW,
                DEVELOPMENT_IMPLEMENT, DEVELOPMENT_VALIDATE, BUILD_CHECK, ARCHITECTURE_DELIVERY_REVIEW,
                QUALITY_JUDGE, SECURITY_REVIEW, ARCHITECTURE_SELECT, MEMORY_SELECTOR, IMPROVEMENT_TRIAGE,
                IMPROVEMENT_DRAFT, IMPROVEMENT_REVIEW);
    }

    /** The agent {@code value} names, when the factory knows it. */
    public static java.util.Optional<AgentId> named(String value) {
        return ids().filter(id -> id.value().equals(value)).findFirst();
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
