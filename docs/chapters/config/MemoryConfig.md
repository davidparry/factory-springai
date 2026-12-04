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
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `MemoryConfig`: `ContextRepository` in `factoryContexts`.

## Training

1. What is `MemoryConfig` responsible for?
2. Which beans does `MemoryConfig` define?
3. What does the `contextCodec` bean of `MemoryConfig` take?
4. Which Embabel pieces does `MemoryConfig` use, and where?

### Answers

1. Where runs and contexts are kept, whichever backend holds each.
2. `clock`, `contextCodec`, `boardEventCodec`, `inMemorySnapshots`, `factoryContexts`.
3. `contextCodec` takes `json` (`JsonMapper`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java).
4. Embabel contexts: `ContextRepository` in `factoryContexts`.
