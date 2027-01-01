# AgentId

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentId.java).

## The type

Stable name of one task-specific agent.

Public surface:

- `AgentId(String value)`
- `AgentId READINESS = new AgentId("readiness")`
- `AgentId ARCHITECTURE_SURVEY = new AgentId("architecture.survey")`: Reads the repository's architecture before readiness refines the requirements, and records it so a later run for the same repository reuses what has not changed.
- `AgentId REQUIREMENTS_CATALOG = new AgentId("requirements.catalog")`: Writes the spec catalog from a READY story.
- `AgentId CLARIFICATION = new AgentId("clarification")`
- `AgentId DESIGN_COMPONENTS = new AgentId("design.components")`
- `AgentId DESIGN_RISKS = new AgentId("design.risks")`
- `AgentId DESIGN_TASK_PLAN = new AgentId("design.task-plan")`
- `AgentId TRACEABILITY = new AgentId("traceability")`
- `AgentId ARCHITECTURE_DESIGN_REVIEW = new AgentId("architecture.design-review")`: Reads the component draft and the task plan against the requirements and the code that is there, after traceability, and sends the components or the task plan back with what to change.
- `AgentId DESIGN_TECHNICAL = new AgentId("design.technical")`: Surveys the application the run points at and writes the technical design after the design review approves the components and the task plan.
- `AgentId TESTS_SETUP = new AgentId("tests.setup")`: Chooses the recipe that adds JUnit or Cucumber to each unit of a checkout that lacks them.
- `AgentId TESTS_SCENARIOS = new AgentId("tests.scenarios")`: Writes a Cucumber scenario for each acceptance criterion of the requirements this run wrote.
- `AgentId TESTS_UNIT = new AgentId("tests.unit")`: Writes the step definitions, the unit tests, and the throwing production stubs and methods that make every scenario and test fail until the production code exists.
- `AgentId TESTS_RED_REVIEW = new AgentId("tests.red-review")`: Judges observed RED evidence inside the unit step using the decision model.
- `AgentId ARCHITECTURE_REVIEW = new AgentId("architecture.review")`: Reads the scenarios, the unit tests, the stubs and the methods against the requirements, the technical design and the code that is there, and sends the scenarios or the unit tests back with what to change.
- `AgentId DEVELOPMENT_IMPLEMENT = new AgentId("development.implement")`: Proposes scoped production changes or identifies the artifact blocking implementation.
- `AgentId DEVELOPMENT_VALIDATE = new AgentId("development.validate")`: Independently judges the applied change against the confirmed requirements and RED tests.
- `AgentId BUILD_CHECK = new AgentId("build.check")`: Runs the fixed build and verifies that the reviewed RED tests now pass.
- `AgentId ARCHITECTURE_DELIVERY_REVIEW = new AgentId("architecture.delivery-review")`: Reviews the applied change and its build evidence against the approved design.
- `AgentId QUALITY_JUDGE = new AgentId("quality.judge")`: Scores one output against its pack's rubric, inside that output's attempt.
- `AgentId SECURITY_REVIEW = new AgentId("security.review")`: Assesses security at each checkpoint of an assured run, and on its own for an admin.
- `AgentId ARCHITECTURE_SELECT = new AgentId("architecture.select")`: Scores the proposed design alternatives; code then selects one.
- `AgentId MEMORY_SELECTOR = new AgentId("memory-selector")`: Chooses which overflowing memory goes into another agent's prompt.
- `AgentId IMPROVEMENT_TRIAGE = new AgentId("improvement.triage")`: Names the agent that failed and the kind of change.
- `AgentId IMPROVEMENT_DRAFT = new AgentId("improvement.draft")`: Writes the allowlisted file triage named.
- `AgentId IMPROVEMENT_REVIEW = new AgentId("improvement.review")`: Accepts or rejects that draft.
- `static java.util.stream.Stream<AgentId> ids()`: Every agent the factory names.
- `static java.util.Optional<AgentId> named(String value)`: The agent `value` names, when the factory knows it.
- `boolean improvement()`: An improvement-workflow agent.
- `String toString()`

## Training

1. What is `AgentId` responsible for?
2. Which methods does `AgentId` expose?
3. What does the test `anAgentNeedsAnId` cover?

### Answers

1. Stable name of one task-specific agent.
2. `ids`, `named`, `improvement`, `toString`.
3. `anAgentNeedsAnId` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentIdTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentIdTest.java) is the first test of `AgentId`. It exercises the behavior named by that method: an agent needs an id.
