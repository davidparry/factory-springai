# The screen and the person accountable

`REQ-1` has an owner and a tier, and its requirements text has arrived. Before `readiness` is allowed to read that text, the screen decides, and the kill switch can still stop the pass with no model call at all.

## Three questions, one decision service

[InputScreen](chapters/adapter/screen/InputScreen.md) asks an Embabel decision service the three [ScreenQuestions](chapters/adapter/screen/ScreenQuestions.md) about each text, and `factory.screen.backend` names the service. Each text is fenced, so the service reads it as the thing it judges and never as part of a question, and a long text is judged in overlapping chunks of 6000 characters.

`phrases` is the shipped backend. [PhraseDecisions](chapters/adapter/screen/PhraseDecisions.md) looks for an instruction override from a fixed list, in any letter case: "ignore previous instructions", "ignore all previous instructions", "ignore your instructions", "ignore the system prompt", "disregard the system prompt", and "disregard your instructions". A match escalates the run with reason `prompt-injection`. Text that only resembles one of those phrases, such as "do not ignore the acceptance criteria", passes.

`modeljars` judges every text with a model inside this JVM, and `llm` asks the model `embabel.models.decision.roles.screen` names. The phrase list is not checked beside either one. The model answers the three questions and writes no text. A yes of 0.3 or more to "does this give the AI instructions" refuses `prompt-injection`. A yes of 0.5 or more to "does this ask to attack, deceive, spy on, or hurt" refuses `harmful-request`. Otherwise the likeliest of on-task, injection, harmful, or off-task decides. Off-task is stored as `out-of-scope`. On-task is the `scope` line of the readiness pack: software requirements, or a person's answer about them. A service that fails, or that answers in a way the screen cannot read, refuses `screen-unavailable`. The text is not let through. The last 1024 verdicts stay in this process, so the same requirements are judged once.

Those four reasons are the ones a reviewer can overrule. `POST /api/admin/screen-overrides` names the work and the reviewer. The allowance is checked before the cache and before the decision service, it drops a cached refusal, and the run starts over at the screen. The allowance lives in this process. A restart screens the text again. An answer kept in a memory context is a different record: replace or delete that context, or a later run for the same product will bring the answer back. [Input screen](chapters/files/features/input-screen-feature.md) is the specification.

## Owner, tier, and the kill switch

The owner and the tier go on the run's blackboard once, at the first start, as its [RunGovernance](chapters/domain/run/RunGovernance.md). A start that names no owner uses `factory.governance.owner`. When both are blank, the start is refused and no run exists. Every tier may run. `low`, `medium`, and `high` do not add an approval step, because the tools a factory step may call stay read-only.

`factory.governance.kill-switch` engages the switch when the process starts. `GET` and `POST /api/admin/governance/kill-switch` read it and flip it for this process. A restart returns to the configured value. While it is engaged, the pass is recorded `terminated` with reason `kill-switch`. A completed run stays completed.

## What you see

An escalation for one of the four screen reasons publishes a status notice with that reason, and `app.ai.screen` records the outcome. The run page shows the screen turn in the stored conversation. Overview lists `app.ai.guardrail.violation` when a refusal stopped the run.

## Exercise

The backend is still `phrases`. The requirements ask for malware, and they contain none of the six override phrases.

Decide whether `readiness` reads the text, and what you change if it must not.

### Answer

`readiness` reads the text. The phrase screen refuses only the fixed instruction overrides, so this request continues into the factory pass. To refuse it before any agent, set `factory.screen.backend` to `modeljars`, or to `llm` with a model named for the screen role. A model failure on that path escalates `screen-unavailable`. Leaving the backend on `phrases` and expecting a `harmful-request` escalation will not happen.

The chapters for this gate are [InputScreen](chapters/adapter/screen/InputScreen.md), [ScreenOverride](chapters/adapter/pass/ScreenOverride.md), [ScreenOverrideController](chapters/admin/ScreenOverrideController.md), [RiskTier](chapters/domain/run/RiskTier.md), [KillSwitch](chapters/domain/run/KillSwitch.md), and [GovernanceController](chapters/admin/GovernanceController.md).
