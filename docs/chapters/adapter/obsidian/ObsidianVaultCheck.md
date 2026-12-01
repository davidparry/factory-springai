# ObsidianVaultCheck

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianVaultCheck.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianVaultCheck.java).

## The type

Logs once the application is ready where long-term memory is kept and how many notes and contexts the factory's folder holds, warning about notes skipped as unreadable and about a folder the factory cannot read or write. The check runs off the startup thread, so a large vault does not hold up startup.

Public surface:

- `ObsidianVaultCheck(ObsidianPropositionRepository repository)`
- `void onApplicationEvent(ApplicationReadyEvent event)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ObsidianVaultCheck uses `Logger` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. `ObsidianVaultCheck.onApplicationEvent` uses `ApplicationReadyEvent`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ObsidianVaultCheck implements `ApplicationListener`.

## Training

1. What is `ObsidianVaultCheck` responsible for?
2. Which methods does `ObsidianVaultCheck` expose?
3. What does the test `itReportsWhereLongTermMemoryIsKeptAndWhatWasSkipped` cover?

### Answers

1. Logs once the application is ready where long-term memory is kept and how many notes and contexts the factory's folder holds, warning about notes skipped as unreadable and about a folder the factory cannot read or write.
2. `onApplicationEvent`.
3. `itReportsWhereLongTermMemoryIsKeptAndWhatWasSkipped` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianVaultCheckTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianVaultCheckTest.java) is the first test of `ObsidianVaultCheck`. It exercises the behavior named by that method: it reports where long term memory is kept and what was skipped. Other tests in that file: `anEmptyVaultIsReportedWithoutWarnings`, `aFolderTheFactoryCannotWriteToIsReported`, `aVaultThatCannotBeReadIsReportedRatherThanThrown`, `theCheckRunsOffTheStartupThread`.
