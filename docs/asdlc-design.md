# Designing from a ready verdict

Readiness for `REQ-1` has stored `READY`, and the criteria list cites `AC-1`. The factory now has one sequence left, and it will not skip ahead inside it. You are going to walk that sequence until either the run completes or a check stops a step.

[PassSteps](chapters/adapter/pass/PassSteps.md) runs four agents in order, each from its own `Designing` stage, and a success moves the run to the next one. Every one of them reads the requirements on the run's blackboard, and `design.components` also reads people's answers. The task plan and traceability also read the component draft their answers are checked against. Each output goes on the blackboard beside the try that produced it, and the next step reads it there. [Design branch](chapters/files/features/design-branch-feature.md) is the specification.

Each output type carries its check as a Jakarta constraint, and [DesignChecks](chapters/adapter/pass/DesignChecks.md) validates it against what the run holds. Embabel validates the model's answer before handing it over. When a check fails, Embabel tells the model what was wrong and asks once more, so a failed try can take two model calls. An answer that still fails is a failed try, which the step's retry tries again after its backoff. After 3 failed tries in a row, the run escalates with `consecutive-failures`, unless the pack's `failed` rule asks a person first.

## The four steps

1. `design.components` receives the requirements and the answers. [DesignGuard](chapters/domain/design/DesignGuard.md) requires at least one component, and every component must cite a requirement id that appears in the requirements text. A draft that breaks a rule fails the try as `schema-invalid`. The risks agent is not started on a draft the check refused.
2. `design.risks` receives the requirements. Its output is a risk list on the blackboard.
3. `design.task-plan` receives the requirements and the component draft. [TaskPlanGuard](chapters/domain/design/TaskPlanGuard.md) requires every task to cite a requirement id that a component on the newest draft cites. A task that cites any other id, or a run with no draft, fails the try as a semantic `traceability` failure and counts `app.ai.guardrail.violation` for the rule `traceability`. The traceability agent is not asked to bless a plan the check refused.
4. `traceability` receives the requirements and the component draft. [TraceabilityGuard](chapters/domain/design/TraceabilityGuard.md) requires the report to cover exactly the draft's requirement ids, and every task in the newest plan to cite an id on that draft. A mismatch fails the try as `traceability`, with the same guardrail count.

When the fourth step has succeeded, the run reaches its goal. It is `completed`, it is archived, a status notice is published, the answers people gave are copied into its contexts, and what it learned is left in long-term memory. That memory is the next lesson.

## What you see

The run page shows one succeeded try per agent, in the order above, and the metrics line names the status and the reason. A failure on the task-plan step shows reason `traceability` on each of its tries, with no traceability step beside them. `completed` is the status that means all four outputs are on the blackboard.

## Exercise

The component draft cites `REQ-1`. The task-plan model adds a task that cites `REQ-9`, and it does so again on every try.

Decide which agent runs next, and what must not be recorded as `completed`.

### Answer

`design.task-plan` fails with reason `traceability`. Embabel shows the model the reason and asks again within the try, and the step's retry tries twice more. `traceability` does not run on that plan. After the third failed try, the run is `escalated` with `consecutive-failures`. It is not `completed`, and it is not archived. A try whose plan cites only `REQ-1` would have let the run go on to `traceability`.
