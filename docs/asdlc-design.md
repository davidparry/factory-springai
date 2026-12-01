# Designing from a ready verdict

Readiness for `REQ-1` has stored `READY`, and the criteria list cites `AC-1`. The factory now has one sequence left, and it will not skip ahead inside it. You are going to walk that sequence until either the run completes or a guard stops a step.

[ReadinessThenDesign](chapters/domain/run/ReadinessThenDesign.md) runs four agents, each once, at attempt 1. Every one of them reads the requirements on the board. The task plan and traceability also read the component draft their answers are checked against. The packs write no memory slice. The runtime records each structured output as the succeeded step, and the next guard reads that record. [Design branch](chapters/files/features/design-branch-feature.md) is the specification.

## The four steps

1. `design.components` receives the requirements. [DesignGuard](chapters/domain/design/DesignGuard.md) requires at least one component, and every component must cite a requirement id. When the board holds requirements, every cited id has to appear in that text. A draft that breaks a rule fails the attempt as `schema-invalid`. The step can be retried. The risks agent is not started on a draft the guard refused.
2. `design.risks` receives the same requirements. Its output is a risk list on the succeeded step.
3. `design.task-plan` receives the requirements and the component draft. [TaskPlanGuard](chapters/domain/design/TaskPlanGuard.md) requires every task to cite a requirement id that a component on the newest draft cites. A task that cites any other id, or a board with no draft, fails the attempt as a semantic `traceability` failure. The step's own retry can mend the plan. The traceability agent is not asked to bless a plan the guard refused.
4. `traceability` receives the requirements and the component draft. [TraceabilityGuard](chapters/domain/design/TraceabilityGuard.md) requires the report to cover exactly the draft's requirement ids, and every task in the newest plan to cite an id on that draft. A mismatch fails the attempt as `traceability`. The coordinator records the run `failed` with that reason and counts `app.ai.guardrail.violation` for the rule `traceability`.

When the fourth step has succeeded, the policy is finished. The run is `completed`, the board is archived, a status notice is published, and the completed run may propose what it learned into its contexts. That proposal is the next lesson.

## What you see

The run page shows one succeeded step per agent, in the order above, and the metrics line names the status and the reason. A failure on the task-plan step shows reason `traceability` on that step, with no traceability step beside it. A failure on the traceability step shows the same reason and a guardrail count. `completed` is the status that means all four outputs are on the board.

## Exercise

The component draft cites `REQ-1`. The task-plan model adds a task that cites `REQ-9`.

Decide which agent runs next, and what must not be recorded as `completed`.

### Answer

`design.task-plan` fails with reason `traceability`. `traceability` does not run on that plan. The run is not `completed`, and it is not archived. A retry of the task-plan step can replace the plan with one whose tasks cite `REQ-1`. A plan that still cites `REQ-9` when retries are exhausted stops the pass as `failed`. The traceability agent never receives it.
