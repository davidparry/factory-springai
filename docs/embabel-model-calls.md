# A step asks a model

`REQ-1` is ready, and `design.components` drafts its components. This lesson follows one try of that step:
- the prompt runner it opens;
- the role that picks its model;
- the guardrails that may refuse the call;
- how the reply is bound and checked;
- what a failure does.

The factory writes no model client, no retry loop and no fallback list of its own. Each of those is an Embabel piece.

## Opening the runner

[AgentPack](chapters/adapter/pass/AgentPack.md) opens the step's runner with `context.promptRunner(LlmOptions.withLlmForRole("design.components"), ...)`, under the agent's id. On top of it:

- [RoleStepModels](chapters/adapter/llm/RoleStepModels.md) adds two of Embabel's guardrails, [SpendGuardRail](chapters/adapter/llm/SpendGuardRail.md) and `TokenBudgetGuardRail`.
- A pack with a system template has it rendered by Embabel's `TemplateRenderer` and set with `withSystemPrompt`. Of the shipped packs, only `readiness` has one.
- [LongTermStepMemory](chapters/adapter/longterm/LongTermStepMemory.md) adds DICE's `Memory` (lesson 8), and [FactoryTools](chapters/adapter/tools/FactoryTools.md) adds the tools (lesson 5).
- `rendering("design.components")` renders `prompts/design.components.jinja` from the step's values `requirements`, `answers`, `note` and `components`. `createObject(ComponentDraft.class, model)` asks for the reply as that record.

Embabel puts the current date at the head of every prompt. On the `decision` role, `AgentPack` puts an empty contribution in the date's place. That covers readiness, traceability and the improvement packs: the judge runs at temperature zero, and so it gets the same prompt for the same text on any day.

## The role picks the model, on every call

Embabel asks its `RoleResolver` which model the role `design.components` means, on every call. [FactoryRoleResolver](chapters/adapter/llm/FactoryRoleResolver.md) answers with the first of the agent's models that is neither cooling down nor over a spend budget. Its answer is a `RoleResolution` naming the `LlmService` and its `LlmOptions`. On the shipped settings, the design role's models are Claude Sonnet 5.5, then the Ollama model in its `fallbacks`.

[ModelServices](chapters/adapter/llm/ModelServices.md) builds one `LlmService` per configured model, through its provider:
- [AnthropicModels](chapters/adapter/llm/AnthropicModels.md) uses Embabel's `AnthropicModelFactory`. It sets Claude's thinking budget with `Thinking`, and its prompt cache with `AnthropicCachingConfig`.
- [OpenAiModels](chapters/adapter/llm/OpenAiModels.md) uses `OpenAiCompatibleModelFactory`, and passes a model's reasoning effort.
- [OllamaModels](chapters/adapter/llm/OllamaModels.md) and [ModelJarsModels](chapters/adapter/modeljars/ModelJarsModels.md) wrap a Spring AI chat model in Embabel's `SpringAiLlmService`. Their `OptionsConverter` passes the window, the seed and the think switch.

Every service carries a `PricingModel`: the model's prices from `factory.models.prices`, or Embabel's free `ALL_YOU_CAN_EAT` when it has none. [LlmConfig](chapters/config/LlmConfig.md) registers every model with Embabel by name, so Embabel lists them all and a decision role can name one.

## Before the call: guardrails

Embabel runs a call's guardrails on the prompt before sending it.
- `SpendGuardRail`, a `UserInputGuardRail`, refuses the call when the model the role would get has used up a spend budget. The role gets such a model only once every one of its models has.
- `TokenBudgetGuardRail` refuses a prompt larger than the chosen model's `max-prompt-tokens`, or than its Ollama window less its reply.

A refusal is a `GuardRailViolationException`. [StepFailures](chapters/adapter/pass/StepFailures.md) reads it as `budget` or `context-budget`, both fatal, because sending the same prompt again cannot help.

## The reply: binding and validation

`createObject` binds the reply's JSON to `ComponentDraft` and validates it against the record's constraints. `@CitesRequirements` is checked by [DesignChecks](chapters/adapter/pass/DesignChecks.md) against the requirements on the run's blackboard. When the reply breaks a constraint, Embabel tells the model what was wrong and asks once more.

A reply that still breaks it, or does not bind, or is empty, fails the try:

| What Embabel throws | Reason code | Kind |
| --- | --- | --- |
| `InvalidLlmReturnTypeException` | `schema-invalid`, or `traceability` for a trace constraint | semantic |
| `InvalidLlmReturnFormatException` | `unparseable` | semantic |
| `EmptyLlmResponseException` | `empty-output` | semantic |
| `MaxIterationsExceededException`, past the tool loop's 20 iterations | `tool-limit` | semantic |

Embabel cancels a call that takes longer than 5 minutes (`embabel.agent.platform.llm-operations.prompts.default-timeout`). Each call that answers is an `LlmInvocation` on the process, and the step records the model of the last one in its [StepAttempt](chapters/domain/agent/StepAttempt.md).

## A failed try, and Embabel's retry

[PassSteps](chapters/adapter/pass/PassSteps.md) records the failed try as a `StepAttempt`, then decides, in order:

1. A `tries` rule in the pack's `human` block that holds asks a person (lesson 6).
2. A fatal failure ends the step with `Failed`, or at the pack's `failed` rule. The exception is a fatal failure that put its model aside, such as a refused key, while the role has another model: that one is tried again.
3. The third failure in a row escalates the run with `consecutive-failures`, or goes to the `failed` rule.
4. Anything else throws `ActionException.Transient`. Embabel's action retry runs `design` again after its backoff: `factory.runs.retry`, 3 attempts, the first pause 1 second, doubling up to 8. Embabel's own default would be 5 attempts from 10 seconds.

The retry reaches another model because of an event. [ModelEvents](chapters/adapter/llm/ModelEvents.md) hears Embabel's `LlmCallFailedEvent`. A model that is down, rate limited, refusing the key, missing, timing out or out of credit goes on [ModelCooldowns](chapters/adapter/llm/ModelCooldowns.md). The next try's role resolution passes over it. `LlmInvocationEvent` adds a call's tokens and cost to the agent's spend.

## REQ-1, with Claude unavailable

1. The first try resolves `design.components` to Claude. Anthropic answers 503, which `StepFailures` reads as `provider-unavailable`, transient.
2. `ModelEvents` puts Claude on cooldown. `PassSteps` records try 1 as failed and throws `ActionException.Transient`.
3. Embabel waits 1 second and runs `design` again. The role now resolves to the Ollama fallback, which answers.
4. The draft cites `REQ-9`, which the requirements do not hold. Embabel sends the violation back, and the second answer cites only real ids.
5. Try 2 is recorded as succeeded on the Ollama model. The `ComponentDraft` goes on the blackboard, and the run moves to `Designing("design.risks")`.

## What you see

The work page lists each `StepAttempt` with its step, its try, its model, its outcome and its reason. [Model fallback](chapters/files/features/model-fallback-feature.md), [guardrails](chapters/files/features/guardrails-feature.md), [context budget](chapters/files/features/context-budget-feature.md) and [retries](chapters/files/features/retries-feature.md) specify this lesson's behaviour.

## Training

1. Which piece picks `design.components`' model, and when?
2. A draft cites a requirement the run does not hold. Which pieces catch it, and what happens?
3. Why does a refused API key not fail the run while the role has another model?

### Answers

1. `FactoryRoleResolver`, Embabel's `RoleResolver` for the factory, on every call: the first of the agent's models that is neither cooling down nor over a spend budget.
2. Embabel validates the bound `ComponentDraft`, and `DesignChecks.Cites` fails `@CitesRequirements`. Embabel asks once more with the violation. If the reply still breaks it, the try fails as `schema-invalid`, and `ActionException.Transient` hands it to Embabel's retry.
3. The refusal is fatal, but `ModelEvents` puts the model on cooldown, and `PassSteps` sees the role now has another model. So it throws `ActionException.Transient`, and Embabel's retry reaches the next model.

## Exercise

Two different limits can stop `REQ-1` for money. Decide what each one does to the run:
- the pass's calls add up to 20 US dollars;
- every model of the design role has used up its own spend budget.

### Answer

They are different pieces.

The 20 dollars is the run's Embabel `Budget`. Its `MaxCostEarlyTerminationPolicy` stops the process before its next action, and the run is `terminated` with `cost-budget`.

A model's spend budget is the factory's. Once every design model has used its budget up, the role resolves to its first model anyway. `SpendGuardRail` then refuses the call before it is sent, so the try fails as `budget`. No other model is left, so the step ends: the run is `failed` with `budget`, or held for a person when the pack has a `failed` rule.
