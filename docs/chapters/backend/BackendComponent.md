# BackendComponent

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/BackendComponent.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/BackendComponent.java).

## The type

A part of the factory whose backend is chosen in configuration, such as the board, long-term memory, run messages or the prompt screen. Each reads its settings in order and takes the first one set: a memory part reads its own key, then `factory.memory.backend`; messages, archive and secrets read their own key, then `factory.cloud`; spend, events, the screen, the improvement replay and episodes read only their own. With nothing set, memory parts, spend, the improvement replay and episodes stay in this process (`memory`), messages, archive and secrets stay local (`local`) and the screen looks only for phrases (`phrases`). Events are the one list: every backend in it publishes, and it is empty by default.

Public surface:

- `BOARD`: The run board: `MemoryStore`.
- `CONTEXT`: Memory contexts: `ContextRepository`.
- `LONG_TERM`: Long-term propositions: `PropositionRepository`.
- `LOCKS`: Per-context locks: `ContextLocks`.
- `EVENTS("events", null, "factory.memory.events.backends")`: Publishers of board changes: `MemoryListener`.
- `SPEND("spend", "memory", "factory.spend.backend")`: Model spend: `SpendStore`.
- `MESSAGES`: The run intake queue and status topic: `MessageQueue` and `MessageTopic`.
- `ARCHIVE`: Finished runs: `ObjectStore`.
- `SECRETS`: Secrets read by name: `SecretReader`.
- `SCREEN("screen", "phrases", "factory.screen.backend")`: The model that judges text sent to the factory for the prompt screen: `ScreenModel`.
- `IMPROVEMENT("improvement", "memory", "factory.improvement.backend")`: The replay of finished passes: `ImprovementStore`.
- `EPISODES("episodes", "memory", "factory.memory.episodes.backend")`: What each step of a finished run did and how it ended: `EpisodeRepository`.
- `String id()`: The name configuration, messages and `/actuator/info` use, such as `long-term`.
- `boolean many()`: Whether several backends can serve it at once; only events can.
- `List<String> keys()`: The settings read, most specific first.

## Training

1. What is `BackendComponent` responsible for?
2. Which methods does `BackendComponent` expose?
3. Which project types use `BackendComponent`?

### Answers

1. A part of the factory whose backend is chosen in configuration, such as the board, long-term memory, run messages or the prompt screen.
2. `id`, `many`, `keys`.
3. [AwsAutoConfiguration](../adapter/aws/AwsAutoConfiguration.md), [AwsModule](../adapter/aws/AwsModule.md), [AzureModule](../adapter/azure/AzureModule.md), [BackendCheck](BackendCheck.md), [BackendChoice](BackendChoice.md), [BackendSelection](BackendSelection.md), [ChatModelConfig](../config/ChatModelConfig.md), [CloudConfig](../config/CloudConfig.md) and 25 more.
