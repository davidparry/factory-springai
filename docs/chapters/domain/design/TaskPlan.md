# TaskPlan

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlan.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlan.java).

## The type

Structured output of the design-task-plan agent: the tasks the requirements call for, each citing one requirement id. `TaskPlanGuard` fails the task-plan step, and `TraceabilityGuard` the traceability step, when a task cites an id the component draft lacks.

Public surface:

- `TaskPlan(List<Task> tasks)`

Nested record `TaskPlan.Task`: One task: its id, the requirement id it cites and a summary; missing values are empty.

- `Task(String id, String requirementId, String summary)`

## Training

1. What is `TaskPlan` responsible for?
2. How is a `TaskPlan` constructed?
3. What does the test `whatAPlanLeavesOutIsEmpty` cover?

### Answers

1. Structured output of the design-task-plan agent: the tasks the requirements call for, each citing one requirement id.
2. `TaskPlan(List<Task> tasks)`
3. `whatAPlanLeavesOutIsEmpty` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TaskPlanTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TaskPlanTest.java) is the first test of `TaskPlan`. It exercises the behavior named by that method: what a plan leaves out is empty.
