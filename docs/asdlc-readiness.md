# Judging readiness

The screen has let `REQ-1` through. The requirements name acceptance criteria `AC-1` and `AC-2`. The decision model replies `READY`, and the criteria list on that reply is empty. Your job is to decide whether design starts.

## The verdict the run is allowed to trust

[PassSteps](chapters/adapter/pass/PassSteps.md) asks `readiness` for a [ReadinessVerdict](chapters/domain/readiness/ReadinessVerdict.md) through the pack's Jinja template, on the model its role resolves to: a status, a confidence, what is missing, the acceptance criteria it cites, and why. The model proposes that verdict. [ReadinessGuard](chapters/domain/readiness/ReadinessGuard.md) decides whether `READY` may stand. `READY` with an empty criteria list is rewritten to `NEEDS_CLARIFICATION`, and `cited acceptance criterion` is added to what is missing. The run then goes where the rewritten verdict sends it. [Readiness verdict](chapters/files/features/readiness-feature.md) is the specification, including the case this lesson uses.

There is no `clarification` agent. A clarification round is a wait for a person's answer, and the answer starts the next round.

The run's stages take it in this order:

1. No requirements text: escalate with `no-requirements`, before the screen.
2. The first round runs `readiness#1` on the requirements.
3. `READY`: leave this lesson and start the design sequence.
4. `NEEDS_CLARIFICATION`: if this verdict is already on the last allowed round, escalate with `clarification-rounds`. The shipped limit is 3, so the third verdict that still needs clarification escalates at once. On an earlier round, the run waits with reason `awaiting-answers`, asking what the verdict says is missing.
5. A verdict whose status was left out: escalate with `unknown-verdict`.

`POST /api/runs/REQ-1/answers` puts the person's answer on the run's blackboard and resumes the run. The screen reads the answer first, and then `readiness` judges the next round. That round reads the requirements again, and every answer. [Clarification loop](chapters/files/features/clarification-loop-feature.md) bounds that loop.

The verdict goes on the blackboard beside the try that produced it. The prompt holds the whole requirements text and every answer. If it does not fit the model's window, Embabel's token-budget guardrail fails the step with `context-budget` before the call, and the run is `failed`. Nothing is cut to make it fit. [Context budget](chapters/files/features/context-budget-feature.md) is the specification.

## What you see

A downgraded verdict leaves the run `waiting` with reason `awaiting-answers`, and a status notice is published. The verdict on the blackboard carries `NEEDS_CLARIFICATION` and the missing citation. Design agents have no succeeded step. `app.ai.run.status` counts `waiting`.

## Exercise

The model answers `READY` and cites nothing. This is the first readiness round. `factory.runs.max-clarification-rounds` is 3. No answer has been posted.

Decide the status and the reason, and decide whether `design.components` runs.

### Answer

The stored verdict is `NEEDS_CLARIFICATION`, with `cited acceptance criterion` missing. The status is `waiting` and the reason is `awaiting-answers`. `design.components` does not run. The same reply on the third readiness round escalates with `clarification-rounds` and still does not start design. Posting an answer on the waiting run starts the next readiness round. It does not skip the guard.
