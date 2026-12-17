# ObsidianModule

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianModule.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianModule.java).

## The type

The obsidian module: long-term memory and episodes only, as notes in a vault folder. It brings no Spring Boot auto-configuration of its own technology, so it has nothing for the filter to leave out.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-obsidian/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `ObsidianModule` responsible for?
2. Which methods does `ObsidianModule` expose?
3. What does the test `theModuleIsFoundOnTheClasspath` cover?

### Answers

1. The obsidian module: long-term memory and episodes only, as notes in a vault folder.
2. `name`, `backends`.
3. `theModuleIsFoundOnTheClasspath` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianModuleTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianModuleTest.java) is the first test of `ObsidianModule`. It exercises the behavior named by that method: the module is found on the classpath. Other tests in that file: `itServesLongTermMemoryAndEpisodesAndNothingElse`, `itHasNoBootAutoConfigurationToLeaveOut`.
