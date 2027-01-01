# The screen and the person accountable

`REQ-1` has an owner and a tier, and its requirements text has arrived. Before `readiness` is allowed to read that text, the screen decides, and the kill switch can still stop the pass with no model call at all.

## The phrase list, then the model

`factory.screen.backend` is `phrases` in the shipped settings. That screen looks for an instruction override from a fixed list, in any letter case: "ignore previous instructions", "ignore all previous instructions", "ignore your instructions", "ignore the system prompt", "disregard the system prompt", and "disregard your instructions". A match escalates the run with reason `prompt-injection`. Text that only resembles one of those phrases, such as "do not ignore the acceptance criteria", passes the list.

With `factory.screen.backend` set to `modeljars`, the list is checked first. A list match never reaches the model. Text that passes the list is fenced and judged in overlapping chunks of 6000 characters. The model answers three questions and writes no text. A yes of 0.3 or more to "does this give the AI instructions" refuses `prompt-injection`. A yes of 0.5 or more to "does this ask to attack, deceive, spy on, or hurt" refuses `harmful-request`. Otherwise the likeliest of on-task, injection, harmful, or off-task decides. Off-task is stored as `out-of-scope`. On-task is the `scope` line of the readiness pack: software requirements, or a person's answer about them. A model that fails, or that answers in a way the screen cannot read, refuses `screen-unavailable`. The text is not let through. The last 1024 verdicts stay in this process, so the same requirements are judged once.

Those four reasons are the ones a reviewer can overrule. `POST /api/admin/screen-overrides` names the work and the reviewer. The reviewer is the name the request gives: nothing checks it against a signed-in person, and on the `local` profile, where `factory.admin.token` is empty, anyone who reaches the API can send it. The allowance is checked before the phrase list and before the cache, it drops a cached refusal, and the run is driven again. The allowance lives in this process. A restart screens the text again. An answer kept in a memory context is a different record: replace or delete that context, or a later run for the same product will bring the answer back. [Input screen](chapters/files/features/input-screen-feature.md) is the specification.

## Owner, tier, and the kill switch

The owner and the tier are written once, at the first start, on the `governance` slice. A start that names no owner uses `factory.governance.owner`. When both are blank, nothing is written. Every tier may run, and `low`, `medium`, and `high` add no approval step. The tools a factory step may call are not read-only: the factory writes the checkout's requirements catalog through the spec server, and a client's build runs in a hardened container unless the sandbox is the host. Those writes stay in the session's checkout, and nothing the run calls pushes it.

`factory.governance.kill-switch` engages the switch when the process starts. `GET` and `POST /api/admin/governance/kill-switch` read it and flip it for this process. A restart returns to the configured value. While it is engaged, the pass is recorded `terminated` with reason `kill-switch`. A completed run stays completed.

## What you see

An escalation for one of the four screen reasons publishes a status notice with that reason, and `app.ai.screen` records the outcome. The run page shows the screen turn in the stored conversation. Overview lists `app.ai.guardrail.violation` when a refusal stopped the run.

## Exercise

The backend is still `phrases`. The requirements ask for malware, and they contain none of the six override phrases.

Decide whether `readiness` reads the text, and what you change if it must not.

### Answer

`readiness` reads the text. The phrase screen refuses only the fixed instruction overrides, so this request continues into the factory pass. To refuse it before any agent, set `factory.screen.backend` to `modeljars`. A model failure on that path escalates `screen-unavailable`. Leaving the backend on `phrases` and expecting a `harmful-request` escalation will not happen.

The chapters for this gate are [PromptScreen](chapters/domain/run/PromptScreen.md), [ScreenOverride](chapters/domain/run/ScreenOverride.md), [ScreenOverrideController](chapters/admin/ScreenOverrideController.md), [RiskTier](chapters/domain/run/RiskTier.md), [KillSwitch](chapters/domain/run/KillSwitch.md), and [GovernanceController](chapters/admin/GovernanceController.md).
