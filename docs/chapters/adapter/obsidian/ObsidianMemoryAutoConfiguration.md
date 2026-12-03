# ObsidianMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianMemoryAutoConfiguration.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianMemoryAutoConfiguration.java).

## The type

Long-term memory's DICE propositions in an Obsidian vault when that part's backend is `obsidian`, in the folder `factory.obsidian.vault` and `factory.obsidian.folder` name, embedded with Embabel's default embedding model. An `ObsidianVaultCheck` also reports at startup what the vault holds.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend("obsidian")`, `@EnableConfigurationProperties(ObsidianBackendProperties.class)`.

Beans:

- `ObsidianPropositions obsidianPropositions(ObsidianBackendProperties properties, LongTermEmbeddings embeddings, Clock clock)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "obsidian")`
- `ObsidianVaultCheck obsidianVaultCheck(ObsidianPropositions propositions)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "obsidian")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-obsidian/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ObsidianMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ObsidianMemoryAutoConfiguration uses `Bean` in this file.

## Training

1. What is `ObsidianMemoryAutoConfiguration` responsible for?
2. Which beans does `ObsidianMemoryAutoConfiguration` define?
3. What does the test `longTermMemoryOnObsidianIsKeptInTheConfiguredFolderOfTheVault` cover?

### Answers

1. Long-term memory's DICE propositions in an Obsidian vault when that part's backend is `obsidian`, in the folder `factory.obsidian.vault` and `factory.obsidian.folder` name, embedded with Embabel's default embedding model.
2. `obsidianPropositions`, `obsidianVaultCheck`.
3. `longTermMemoryOnObsidianIsKeptInTheConfiguredFolderOfTheVault` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianMemoryAutoConfigurationTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianMemoryAutoConfigurationTest.java) is the first test of `ObsidianMemoryAutoConfiguration`. It exercises the behavior named by that method: long term memory on obsidian is kept in the configured folder of the vault. Other tests in that file: `withoutAnEmbeddingModelPropositionsAreFoundByTheirWords`, `withoutAVaultStartupFailsNamingTheSetting`, `otherBackendsLeaveTheModuleOut`.
