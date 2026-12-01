# AgentId

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentId.java).

## The type

Stable name of one task-specific agent.

Public surface:

- `AgentId(String value)`
- `AgentId READINESS = new AgentId("readiness")`
- `AgentId CLARIFICATION = new AgentId("clarification")`
- `AgentId DESIGN_COMPONENTS = new AgentId("design.components")`
- `AgentId DESIGN_RISKS = new AgentId("design.risks")`
- `AgentId DESIGN_TASK_PLAN = new AgentId("design.task-plan")`
- `AgentId TRACEABILITY = new AgentId("traceability")`
- `AgentId MEMORY_SELECTOR = new AgentId("memory-selector")`: Chooses which overflowing memory goes into another agent's prompt.
- `AgentId IMPROVEMENT_TRIAGE = new AgentId("improvement.triage")`: Names the agent that failed and the kind of change.
- `AgentId IMPROVEMENT_DRAFT = new AgentId("improvement.draft")`: Writes the allowlisted file triage named.
- `AgentId IMPROVEMENT_REVIEW = new AgentId("improvement.review")`: Accepts or rejects that draft.
- `boolean improvement()`: An improvement-workflow agent.
- `String toString()`

## Training

1. What is `AgentId` responsible for?
2. Which methods does `AgentId` expose?
3. What does the test `agentIdsAreTrimmedValueObjects` cover?

### Answers

1. Stable name of one task-specific agent.
2. `improvement`, `toString`.
3. `agentIdsAreTrimmedValueObjects` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java): An `AgentId` is trimmed and equals the constant it spells; `AgentId`, `SkillId` and `ToolId` refuse a blank value, and a `Skill` refuses a blank title or body.
