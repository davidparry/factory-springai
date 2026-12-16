# AgentId

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentId.java).

## The type

Stable name of one task-specific agent.

Public surface:

- `AgentId(String value)`
- `AgentId READINESS = new AgentId("readiness")`
- `AgentId DESIGN_COMPONENTS = new AgentId("design.components")`
- `AgentId DESIGN_RISKS = new AgentId("design.risks")`
- `AgentId DESIGN_TASK_PLAN = new AgentId("design.task-plan")`
- `AgentId TRACEABILITY = new AgentId("traceability")`
- `AgentId DESIGN_TECHNICAL = new AgentId("design.technical")`: Reads the application the run points at and writes the technical design.
- `AgentId IMPROVEMENT_TRIAGE = new AgentId("improvement.triage")`: Names the agent that failed and the kind of change.
- `AgentId IMPROVEMENT_DRAFT = new AgentId("improvement.draft")`: Writes the allowlisted file triage named.
- `AgentId IMPROVEMENT_REVIEW = new AgentId("improvement.review")`: Accepts or rejects that draft.
- `boolean improvement()`: An improvement-workflow agent, which no run's step is.
- `String toString()`

## Training

1. What is `AgentId` responsible for?
2. Which methods does `AgentId` expose?
3. Which project types use `AgentId`?

### Answers

1. Stable name of one task-specific agent.
2. `improvement`, `toString`.
3. [AgentPack](../../adapter/pass/AgentPack.md), [AgentPacks](../../adapter/pass/AgentPacks.md), [CloudConfig](../../config/CloudConfig.md), [FactoryMeters](../../observability/FactoryMeters.md), [HitlConfig](../../config/HitlConfig.md), [HumanBlock](../../adapter/pass/HumanBlock.md), [HumanRequests](../../adapter/pass/HumanRequests.md), [HumanRulebook](HumanRulebook.md) and 11 more.
