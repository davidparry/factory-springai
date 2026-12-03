# model-fallback.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/model-fallback.feature](../../../../factory-app/src/test/resources/features/model-fallback.feature).

## The file

Each step asks Embabel for its agent's role, and the factory's role resolver answers with the first model the category lists that is not cooling down and not over its token or dollar budget, or the agent's dollar budget on it. A call that fails because its model is down, rate-limited, refusing the key or missing puts the model on cooldown, and the step's retry runs on the next model. A bad answer does not move it: the step's retries handle that. Embabel prices every call from the tokens it used, and a budget counts a call once it has returned, so the call that crosses a budget is sent and the next one moves on.

Tags: `@phase2`.

Scenarios:

- design falls back to the local model when Anthropic is overloaded
- a model over its token budget is passed over without being called
- a model over its dollar budget for the day is passed over without being called
- a model over its agent's dollar budget for the day is passed over for that agent only
- the call that crosses an agent's budget is sent, and the next run's call moves on
- every call's cost is counted from the tokens it used
- a judge with no fallbacks retries its own model, then escalates
- a rejected key sends the retry to the fallback, and the next run straight there

## Training

1. What behavior does `model-fallback.feature` specify?
2. Which scenarios does `model-fallback.feature` hold?
3. Which classes run its steps?

### Answers

1. Each step asks Embabel for its agent's role, and the factory's role resolver answers with the first model the category lists that is not cooling down and not over its token or dollar budget, or the agent's dollar budget on it.
2. "design falls back to the local model when Anthropic is overloaded", "a model over its token budget is passed over without being called", "a model over its dollar budget for the day is passed over without being called", "a model over its agent's dollar budget for the day is passed over for that agent only", "the call that crosses an agent's budget is sent, and the next run's call moves on", "every call's cost is counted from the tokens it used", "a judge with no fallbacks retries its own model, then escalates" and "a rejected key sends the retry to the fallback, and the next run straight there".
3. [ModelRoutingSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ModelRoutingSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
