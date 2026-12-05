# A2aConfig

Package `com.davidparry.factory.a2a`. Source: [factory-app/src/main/java/com/davidparry/factory/a2a/A2aConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/a2a/A2aConfig.java).

## The type

Serves the factory as an A2A agent when `factory.a2a.enabled` is true. A task's place in its graph is checkpointed in memory, as the SDK keeps its tasks, so both are this instance's alone.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@ConditionalOnBooleanProperty("factory.a2a.enabled")`.

Beans:

- `A2aServer a2aServer(IntakePump intake, MemoryStore memory, MemoryCodec codec, JsonMapper json, ObjectProvider<BuildProperties> build, Environment environment)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent checkpoints.** CheckpointFeature saves where a run stopped after each node it completes, and a CheckpointStore keeps the latest snapshot of each run. BoardCheckpointStore keeps it on the work's board. The A2A server keeps its tasks' snapshots in memory, as the SDK keeps the tasks. A2aConfig uses `CheckpointStore` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. A2aConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. A2aConfig uses `ConditionalOnBooleanProperty` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. A2aConfig uses `JsonMapper` in this file.

## Training

1. What is `A2aConfig` responsible for?
2. Which beans does `A2aConfig` define?
3. What does the test `theServerIsOffUnlessEnabled` cover?

### Answers

1. Serves the factory as an A2A agent when `factory.a2a.enabled` is true.
2. `a2aServer`.
3. `theServerIsOffUnlessEnabled` in [factory-app/src/test/java/com/davidparry/factory/a2a/A2aConfigTest.java](../../../factory-app/src/test/java/com/davidparry/factory/a2a/A2aConfigTest.java) is the first test of `A2aConfig`. It exercises the behavior named by that method: the server is off unless enabled. Other tests in that file: `anEnabledServerNamesTheBuildAndAsksForTheRunToken`, `anEnabledServerWithoutBuildInfoOrTokenIsAnOpenUnreleasedOne`.
