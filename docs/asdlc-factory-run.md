# One factory pass

A product owner sends the work `REQ-1` with a requirements text, the context `product:billing`, an owner, and a risk tier. You will follow that one pass until the run has a status you can read back, and you will see which second call continues it.

The same pass starts from `POST /api/runs` or from a message on the intake queue. [IntakePump](chapters/domain/run/IntakePump.md) turns either one into one call to [EmbabelRuns](chapters/adapter/pass/EmbabelRuns.md), which runs the work as an Embabel process named after it: `REQ-1` is the process id. A start binds the requirements text to the process. An answer resumes a run that waits for answers. A start with no owner, and no `factory.governance.owner`, is refused before any process exists. A start that omits the tier is stored as `low`.

## What the run does, in order

[FactoryPass](chapters/adapter/pass/FactoryPass.md) is the run as one Embabel agent. Its [stages](chapters/adapter/pass/Stage.md) are Embabel's state machine: each stage's action returns the next stage. The pass runs on the caller's thread until the run ends or waits.

1. A run that already exists is returned as it stands, and no step runs. The exception is a screen escalation whose texts have since been allowed, which starts over at the screen. `running` and `waiting` are resumed by a later call. The final statuses are `completed`, `failed`, `escalated`, and `terminated`, from [RunStatus](chapters/domain/run/RunStatus.md).
2. On the first start, the owner and the tier go on the run's blackboard once, as its [RunGovernance](chapters/domain/run/RunGovernance.md), beside the start time and the context ids. What the run's memory contexts hold is copied in. Blank requirements escalate with `no-requirements` before any step.
3. If the kill switch is engaged, the run is `terminated` with reason `kill-switch`. No model call starts. Embabel checks the switch again before every later action, and each step checks it before its model call. A call already inside a model finishes, and the next step does not start.
4. [InputScreen](chapters/adapter/screen/InputScreen.md) checks the requirements and every answer a person gave, on this run or in a context it drew on. A refusal escalates the run before any step. That path is the next lesson.
5. `readiness` judges the requirements, one round at a time. A `READY` verdict hands the run to the four design steps, in order. A wait for answers becomes `waiting`. An escalation becomes `escalated`. A step that fails for good becomes `failed`, or `escalated` with reason `consecutive-failures` after 3 failed tries in a row. When the last design step succeeds, the run is `completed`.

Succeeded steps are not run again, because each success moves the run to its next stage. A step that was failing keeps its tries, because each try is a [StepAttempt](chapters/domain/agent/StepAttempt.md) on the blackboard. Embabel saves the process's snapshot when it waits and when it ends, so a `waiting` run goes on after a restart from the stage it waited at. A run that a restart stopped before it ever waited has no snapshot, and its next start begins it again. [Retries and resume](chapters/files/features/retries-feature.md) specifies both.

A `waiting`, `completed`, or `escalated` run publishes a status notice: the work id, the status, and the reason. The notice carries no requirement text. A `failed` or `terminated` run is in its snapshot and on `app.ai.run.status`, and it does not publish that notice. Only a `completed` run is archived, as its outcome and every object on its blackboard.

The run stops itself when it crosses a limit in [application.yml](../factory-app/src/main/resources/application.yml): 40 actions, 600000 tokens, 20 US dollars at `factory.models.prices`, 30 minutes from the first start, 3 clarification rounds, or 3 failed tries of one step in a row. Embabel's budget holds the actions, the tokens, and the cost. The deadline and the kill switch are the factory's own early-termination policies, and the deadline leaves out the time the run waited for a person's decision. A limit records `terminated` with the limit's reason, except the clarification-round limit and the failed-try limit, which escalate.

## What you see

`GET /api/runs/REQ-1` returns the status, the reason, the owner, the tier, and the context ids. The body never includes the requirement or the answer. The admin Runs page shows the same run, and the run page shows the recording once the worker has stored it. `app.ai.run.status` counts the status the run entered.

## Exercise

The run for `REQ-1` already says `completed`. Someone posts `POST /api/runs` for `REQ-1` again, with a new requirements text.

Decide what the caller receives, and what must not start.

### Answer

The caller receives the stored `completed` state, and no step runs. Design does not start again, and the new text is not judged. A screen escalation is the final status that can be driven again, and only after those texts are allowed. Any other final status stays as it was recorded.

The chapters for this pass are [RunController](chapters/admin/RunController.md), [IntakeMessage](chapters/domain/run/IntakeMessage.md), [RunStatus](chapters/domain/run/RunStatus.md), [RunStates](chapters/adapter/pass/RunStates.md), and [Intake](chapters/files/features/intake-feature.md).
