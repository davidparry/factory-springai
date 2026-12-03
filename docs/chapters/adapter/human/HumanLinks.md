# HumanLinks

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/HumanLinks.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/HumanLinks.java).

## The type

The index that lets a link's token find its request: the Embabel context `human-link-<sha256>` holds a `LinkTarget`, then the link's `HumanDelivery` records. Every backend's context repository keeps them. Only the token's hash is ever stored.

Public surface:

- `String PREFIX = "human-link-"`: The prefix of every link's index context.
- `HumanLinks(ContextRepository contexts)`
- `static String context(String hash)`: The index context of the link whose token hashes to `hash`.
- `void create(String hash, WorkId run, String request)`: Starts the index of a new link.
- `Optional<LinkTarget> target(String hash)`: The work and request the link with `hash` answers, if it was issued.
- `void delivered(WorkId linkWork, HumanDelivery delivery)`: Records how a notice went for one inbox, on the index context `linkWork` names.
- `List<HumanDelivery> deliveries(String hash)`: Every delivery recorded for the link with `hash`, oldest first.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `HumanLinks` constructor takes `ContextRepository`.

## Training

1. What is `HumanLinks` responsible for?
2. Which methods does `HumanLinks` expose?
3. Which project types use `HumanLinks`?

### Answers

1. The index that lets a link's token find its request: the Embabel context `human-link-<sha256>` holds a `LinkTarget`, then the link's `HumanDelivery` records.
2. `context`, `create`, `target`, `delivered`, `deliveries`.
3. [HitlConfig](../../config/HitlConfig.md), [HumanDesk](../pass/HumanDesk.md), [HumanRequests](../pass/HumanRequests.md), [InboxNotifier](InboxNotifier.md) and [RunConfig](../../config/RunConfig.md).
