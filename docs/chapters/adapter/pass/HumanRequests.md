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

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `HumanRequests`: `OperationContext` in `open` and `reruns`.

## Training

1. What is `HumanRequests` responsible for?
2. Which methods does `HumanRequests` expose?
3. Which project types use `HumanRequests`?
4. Which Embabel pieces does `HumanRequests` use, and where?

### Answers

1. Opens a request for a person when a pack's rule fires: renders its page from the step's values, issues its link, writes the request and the link's hash to the run's blackboard and the link's index, and holds the run at the request.
2. `rules`, `unsent`.
3. [HitlConfig](../../config/HitlConfig.md), [HumanDesk](HumanDesk.md), [PassSteps](PassSteps.md) and [RunConfig](../../config/RunConfig.md).
4. Embabel operation context: `OperationContext` in `open` and `reruns`.
