# Judging readiness

The screen has let `REQ-1` through. The requirements name acceptance criteria `AC-1` and `AC-2`. The decision model replies `READY`, and the criteria list on that reply is empty. Your job is to decide whether design starts.

## The verdict the route is allowed to trust

[FactoryRoute](chapters/adapter/graph/FactoryRoute.md) sends the run to `readiness` for a [ReadinessVerdict](chapters/domain/readiness/ReadinessVerdict.md): a status, a confidence, what is missing, the acceptance criteria it cites, and why. The model proposes that verdict. [ReadinessGuard](chapters/domain/readiness/ReadinessGuard.md) decides whether `READY` may stand. When the requirements and the answers name no public https repository, the first missing item is `the public https repository URL or URLs to check out`. A question about how to build the request, such as an endpoint or a status code, is taken out; when that was all that was missing, and the business behavior is stated, the verdict is READY and the catalog writes the Given/When/Then requirements. The catalog breaks that behavior into one requirement per business behavior, small enough to implement and to review, and it uses the architecture overview and the existing design to keep a behavior that belongs on this project. System-level requirements are a later phase. A request for a different product stays a question. `READY` with an empty criteria list is rewritten to `NEEDS_CLARIFICATION`, and `cited acceptance criterion` is added to what is missing. So is `READY` on requirements where two acceptance criteria contradict each other in a form code can read, such as `AC-2` saying with `not` what `AC-1` says without it, and `which of AC-1 and AC-2 holds` is added. The route then reads the rewritten verdict. [Readiness verdict](chapters/files/features/readiness-feature.md) is the specification, including the case this lesson uses.

There is no `clarification` agent. That id is reserved and has no pack. A clarification round is a wait for a `prior-qa` entry newer than the verdict.

The route reads the board in this order, after every node and on every pass:

1. No requirements text: escalate with `no-requirements`.
2. No successful readiness step yet: run `readiness#1` on the requirements.
3. `READY`: leave this lesson and start the design sequence.
4. `NEEDS_CLARIFICATION`: if this verdict is already on the last allowed round, escalate with `clarification-rounds`. The shipped limit is 3, so the third successful verdict that still needs clarification escalates at once. On an earlier round, a `prior-qa` entry newer than the verdict starts `readiness` at the next round. Otherwise the pass waits with reason `awaiting-answers`.
5. A verdict whose status was left out: escalate with `unknown-verdict`.

`POST /api/runs/REQ-1/answers` appends the person's answer as `prior-qa` and runs one pass. That is the resume. The next readiness round reads the requirements again, and it reads every prior answer. [Clarification loop](chapters/files/features/clarification-loop-feature.md) bounds that loop.

The readiness pack writes the `decisions` slice. It must read the whole `requirements` slice. If those required entries do not fit the model window, the step fails before the call. Preferred and optional memory may be cut. The requirements may not.

## What you see

A downgraded verdict leaves the run `waiting` with reason `awaiting-answers`, and a status notice is published that asks the round's questions, here `cited acceptance criterion`. The decisions entry on the board carries `NEEDS_CLARIFICATION` and the missing citation. Design agents have no succeeded step. `app.ai.run.status` counts `waiting`, `app.ai.clarification.round` counts the wait, and `app.ai.guardrail.violation` counts the downgrade, with the rule `ready-without-citation` and the outcome `corrected`.

## Exercise

The model answers `READY` and cites nothing. This is the first readiness round. `factory.runs.max-clarification-rounds` is 3. No answer has been posted.

Decide the status and the reason, and decide whether `design.components` runs.

### Answer

The stored verdict is `NEEDS_CLARIFICATION`, with `cited acceptance criterion` missing. The status is `waiting` and the reason is `awaiting-answers`. `design.components` does not run. The same reply on the third successful readiness round escalates with `clarification-rounds` and still does not start design. Posting an answer on the waiting run starts the next readiness round. It does not skip the guard.
