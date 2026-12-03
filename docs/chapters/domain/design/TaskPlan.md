# TaskPlan

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlan.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlan.java).

## The type

Structured output of the design-task-plan agent: the tasks the requirements call for, each citing one requirement id. `TaskPlanGuard` fails the task-plan step, and `TraceabilityGuard` the traceability step, when a task cites an id the component draft lacks.

Annotations: `@TracesToDraft`.

Public surface:

- `TaskPlan(List<Task> tasks)`

Nested record `TaskPlan.Task`: One task: its id, the requirement id it cites and a summary; missing values are empty.

- `Task(String id, String requirementId, String summary)`

## Training

1. What is `TaskPlan` responsible for?
2. How is a `TaskPlan` constructed?
3. Which project types use `TaskPlan`?

### Answers

1. Structured output of the design-task-plan agent: the tasks the requirements call for, each citing one requirement id.
2. `TaskPlan(List<Task> tasks)`
3. [BoardTools](../../adapter/tools/BoardTools.md), [DesignChecks](../../adapter/pass/DesignChecks.md), [PassSteps](../../adapter/pass/PassSteps.md), [TaskPlanGuard](TaskPlanGuard.md) and [TraceabilityGuard](TraceabilityGuard.md).
