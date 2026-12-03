# MemoryConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java).

## The type

Where runs and contexts are kept, whichever backend holds each. A run is an Embabel agent process, kept between its waits as a snapshot in the `board` backend; a memory context is an Embabel `Context`, kept in the `context` backend. The in-memory ones are declared here, and a module declares its own for its backend. Every factory `ContextRepository` is primary, over the in-memory one Embabel declares, because only the factory's refuses a write that lost a race.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(MemoryProperties.class)`.

Beans:

- `Clock clock()`
- `ContextCodec contextCodec(JsonMapper json)`: How a context's objects are written as JSON, which every stored context backend uses.
- `BoardEventCodec boardEventCodec(JsonMapper json)`: The one event format every `factory.memory.events.backends` publisher sends.
- `InMemorySnapshots inMemorySnapshots()` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "memory")`: Runs' snapshots in this process, when `factory.memory.board.backend` is `memory`.
- `ContextRepository factoryContexts()` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "memory")`: Contexts in this process, when `factory.memory.context.backend` is `memory`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MemoryConfig uses `EnableConfigurationProperties` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MemoryConfig uses `Bean` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. MemoryConfig uses `JsonMapper` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. MemoryConfig uses `ContextRepository` in this file.

## Training

1. What is `MemoryConfig` responsible for?
2. Which beans does `MemoryConfig` define?
3. What does the `contextCodec` bean of `MemoryConfig` take?

### Answers

1. Where runs and contexts are kept, whichever backend holds each.
2. `clock`, `contextCodec`, `boardEventCodec`, `inMemorySnapshots`, `factoryContexts`.
3. `contextCodec` takes `json` (`JsonMapper`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java).
