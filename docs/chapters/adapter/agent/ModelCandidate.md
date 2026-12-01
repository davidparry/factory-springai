# ModelCandidate

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ModelCandidate.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ModelCandidate.java).

## The type

One model an agent can run on, with what a call on it needs: a client built for it, the budget measured against its window, its estimator, and a planner that fits memory into that budget. `model` is `null` only for agents built by hand in tests.

Public surface:

- `ModelCandidate(ResolvedModel model, ChatClient client, ContextBudget budget, CalibratedTokenEstimator estimator, ContextPlanner planner)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. The `ModelCandidate` constructor takes `ChatClient`.

## Training

1. What is `ModelCandidate` responsible for?
2. How is a `ModelCandidate` constructed?
3. Which project types use `ModelCandidate`?

### Answers

1. One model an agent can run on, with what a call on it needs: a client built for it, the budget measured against its window, its estimator, and a planner that fits memory into that budget.
2. `ModelCandidate(ResolvedModel model, ChatClient client, ContextBudget budget, CalibratedTokenEstimator estimator, ContextPlanner planner)`
3. [AgentRequests](AgentRequests.md), [ChatClientAgent](ChatClientAgent.md), [ChatClientAgentFactory](ChatClientAgentFactory.md) and [ModelFailover](ModelFailover.md).
