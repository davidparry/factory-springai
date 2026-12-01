# model-fallback.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/model-fallback.feature](../../../../factory-app/src/test/resources/features/model-fallback.feature).

## The file

An agent calls its own model first. When that model is down, rate-limited, refusing the key, missing, or out of its token or dollar budget or the agent's dollar budget on it, the call moves to the next model its category lists as a fallback. A bad answer does not move it: the step's retries handle that. Every attempt records the model that answered, what the others did, and what its calls cost at the models' prices.

Tags: `@phase2`.

Scenarios:

- design falls back to the local model when Anthropic is overloaded
- a model over its token budget is skipped without being called
- a model over its dollar budget for the day is skipped without being called
- a model over its agent's dollar budget for the day is skipped without being called
- a call whose next request could pass its agent's per-call limit moves on without sending it
- every call's cost is counted from the tokens it used
- a call that read most of its prompt from the cache is costed at the cache prices
- a judge with no fallbacks retries its own model, then escalates
- a rejected key sends the next run straight to the fallback

## Training

1. What behavior does `model-fallback.feature` specify?
2. Which scenarios does `model-fallback.feature` hold?
3. Which classes run its steps?

### Answers

1. An agent calls its own model first.
2. "design falls back to the local model when Anthropic is overloaded", "a model over its token budget is skipped without being called", "a model over its dollar budget for the day is skipped without being called", "a model over its agent's dollar budget for the day is skipped without being called", "a call whose next request could pass its agent's per-call limit moves on without sending it", "every call's cost is counted from the tokens it used", "a call that read most of its prompt from the cache is costed at the cache prices", "a judge with no fallbacks retries its own model, then escalates" and "a rejected key sends the next run straight to the fallback".
3. [GuardrailSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/GuardrailSteps.java), [ModelRoutingSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ModelRoutingSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
