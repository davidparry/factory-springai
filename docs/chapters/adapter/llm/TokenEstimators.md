# TokenEstimators

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/TokenEstimators.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/TokenEstimators.java).

## The type

One calibrated estimator per model, shared by every agent on that model so that each call's reported usage improves the estimates of all of them.

Public surface:

- `TokenEstimators(TokenEstimator base)`
- `CalibratedTokenEstimator forModel(ResolvedModel model)`

## Training

1. What is `TokenEstimators` responsible for?
2. Which methods does `TokenEstimators` expose?
3. Which project types use `TokenEstimators`?

### Answers

1. One calibrated estimator per model, shared by every agent on that model so that each call's reported usage improves the estimates of all of them.
2. `forModel`.
3. [ChatModelConfig](../../config/ChatModelConfig.md), [GraphImprovementWorkflow](../graph/GraphImprovementWorkflow.md), [ImprovementConfig](../../config/ImprovementConfig.md) and [PackAgentFactory](../agent/PackAgentFactory.md).
