# ObsidianBackendProperties

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianBackendProperties.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianBackendProperties.java).

## The type

`factory.obsidian.*`: the vault that holds long-term memory or episodes, and the factory's folder in it.

Annotations: `@ConfigurationProperties("factory.obsidian")`.

Public surface:

- `Path getVault()`
- `void setVault(Path vault)`
- `String getFolder()`
- `void setFolder(String folder)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ObsidianBackendProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ObsidianBackendProperties` responsible for?
2. Which methods does `ObsidianBackendProperties` expose?
3. What does the test `theFactoryKeepsItsNotesInAFolderOfTheVault` cover?

### Answers

1. `factory.obsidian.*`: the vault that holds long-term memory or episodes, and the factory's folder in it.
2. `getVault`, `setVault`, `getFolder`, `setFolder`.
3. `theFactoryKeepsItsNotesInAFolderOfTheVault` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianBackendPropertiesTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianBackendPropertiesTest.java) is the first test of `ObsidianBackendProperties`. It exercises the behavior named by that method: the factory keeps its notes in a folder of the vault. Other tests in that file: `withoutAVaultTheSettingIsNamed`, `aBlankFolderIsRefused`, `aFolderOutsideTheVaultIsRefused`.
