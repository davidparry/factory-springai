# ProfileConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ProfileConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ProfileConfig.java).

## The type

The profile every agent pack is composed with. Its rules reach a prompt only as the instructions of a required procedure, a default or a preference; a hard constraint names the checks that enforce it, and the factory does not start until each of them is bound to its agent.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `CompiledProfile compiledProfile(ResourceLoader resourceLoader, boolean enabled, String project)`: None unless `factory.memory.v2.profiles.enabled` is set; then `profiles/factory.yml`, with the overlay of the `factory.memory.v2.profiles.project` when one is named.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ProfileConfig uses `Value` in this file.

## Training

1. What is `ProfileConfig` responsible for?
2. Which beans does `ProfileConfig` define?
3. What does the test `withoutTheSettingEveryPackIsComposedWithNoProfile` cover?

### Answers

1. The profile every agent pack is composed with.
2. `compiledProfile`.
3. `withoutTheSettingEveryPackIsComposedWithNoProfile` in [factory-core/src/test/java/com/davidparry/factory/config/ProfileConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ProfileConfigTest.java) is the first test of `ProfileConfig`. It exercises the behavior named by that method: without the setting every pack is composed with no profile. Other tests in that file: `withTheSettingThePacksAreComposedWithTheFactorysDefaults`, `aNamedProjectLaysItsOverlayOnTheDefaults`, `aProjectWithoutAnOverlayStopsStartup`.
