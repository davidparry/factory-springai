# TaskPlanBrief

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlanBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlanBrief.java).

## The type

What the design-task-plan agent is shown: the requirements and the component draft whose requirement ids its tasks must cite, as `TaskPlanGuard` checks them against the board, and on a round the design review sent back, the plan of the round it replaces and what the review found in it. The first round's message is the one `RequirementsAndDraft` renders.

Public surface:

- `TaskPlanBrief(String requirements, ComponentDraft draft, TaskPlan previous, List<String> notes)`
- `TaskPlanBrief(String requirements, ComponentDraft draft)`: The first round's brief: the requirements and the draft alone.
- `String render()`: The agent's user message: the requirements and the draft, then the earlier plan and the notes when there are any.

## Training

1. What is `TaskPlanBrief` responsible for?
2. Which methods does `TaskPlanBrief` expose?
3. Which project types use `TaskPlanBrief`?

### Answers

1. What the design-task-plan agent is shown: the requirements and the component draft whose requirement ids its tasks must cite, as `TaskPlanGuard` checks them against the board, and on a round the design review sent back, the plan of the round it replaces and what the review found in it.
2. `render`.
3. [AgentConfig](../../config/AgentConfig.md) and [FactoryRoute](../../adapter/graph/FactoryRoute.md).
