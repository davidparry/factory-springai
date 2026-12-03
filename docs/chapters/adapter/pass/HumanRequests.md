# HumanRequests

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/HumanRequests.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/HumanRequests.java).

## The type

Opens a request for a person when a pack's rule fires: renders its page from the step's values, issues its link, writes the request and the link's hash to the run's blackboard and the link's index, and holds the run at the request. A step a person has sent back `max-reruns` times escalates instead. The link's token is kept only in memory, until the notice of the wait sends it.

Public surface:

- `HumanRequests(HumanRulebook rulebook, RequestTokens tokens, HumanLinks links, Clock clock, PassListener listener)`
- `HumanRules rules(AgentId agent)`: The rules `agent`'s pack sets for holding a run for a person.
- `Optional<RequestTokens.Issued> unsent(String request)`: The link this node issued for `request` and has not sent yet, once.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. HumanRequests uses `OperationContext` in this file.

## Training

1. What is `HumanRequests` responsible for?
2. Which methods does `HumanRequests` expose?
3. Which project types use `HumanRequests`?

### Answers

1. Opens a request for a person when a pack's rule fires: renders its page from the step's values, issues its link, writes the request and the link's hash to the run's blackboard and the link's index, and holds the run at the request.
2. `rules`, `unsent`.
3. [HitlConfig](../../config/HitlConfig.md), [HumanDesk](HumanDesk.md), [PassSteps](PassSteps.md) and [RunConfig](../../config/RunConfig.md).
