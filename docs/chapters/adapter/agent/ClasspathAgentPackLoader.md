# ClasspathAgentPackLoader

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoader.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoader.java).

## The type

Loads every agent pack on the classpath, each `agents/<pack>/agent.md` with its sibling `system.md` and the `skills/*.md` files it lists, as an `AgentPack`. A pack without an `id`, a `model-role` or a non-blank `system.md`, a pack whose `scope` is blank, a listed skill without its file, a skill file the pack does not list, and a classpath without any pack all fail startup.

Annotations: `@Component`.

Public surface:

- `ClasspathAgentPackLoader(ResourceLoader resourceLoader)`
- `Optional<String> packDirectory(AgentId id)`: The repository directory of the pack with `id`, such as `agents/readiness/`, or empty when no pack has that id.
- `List<AgentPack> load()`: Every pack on the classpath, sorted by agent id.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ClasspathAgentPackLoader uses `ApplicationConversionService` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `ClasspathAgentPackLoader` constructor takes `ResourceLoader`.

## Training

1. What is `ClasspathAgentPackLoader` responsible for?
2. Which methods does `ClasspathAgentPackLoader` expose?
3. What does the test `loadsTheReadinessAndDesignComponentPacksFromTheClasspath` cover?

### Answers

1. Loads every agent pack on the classpath, each `agents/<pack>/agent.md` with its sibling `system.md` and the `skills/*.md` files it lists, as an `AgentPack`.
2. `packDirectory`, `load`.
3. `loadsTheReadinessAndDesignComponentPacksFromTheClasspath` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoaderTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoaderTest.java) is the first test of `ClasspathAgentPackLoader`. It exercises the behavior named by that method: loads the readiness and design component packs from the classpath. Other tests in that file: `theReadinessPackAloneSaysWhatItAccepts`, `aBlankScopeIsRefusedRatherThanReadAsNone`, `aLongTermBlockNamesItsScopeAndEagerOrderAndUnsetValuesTakeTheDefaults`, `aLongTermBlockWithAnUnknownKeyTypeOrOrderOrNoTopicIsRefused`, `aReadItemMayNameItsPriorityAndOrderAndAPlainNameIsPreferredNewestFirst`, `aReadItemWithAnUnknownPriorityOrKeyIsRefused`, `aSliceListedUnderBothReadAndReadAllIsRefused`, `anLlmBlockSetsWhatTheAgentAsksOfItsModelAndThePacksShippedSetNone`, `anLlmBlockWithAnUnknownKeyOrAValueOfTheWrongKindIsRefused`, `aMisspeltMemoriesKeyIsRefusedRatherThanIgnored`, `keysAreRelaxedTheWayApplicationYmlKeysAre`, `toolMinimumsBindAndAMissingMapIsNone`, `toolMaximumsBindBesideTheMinimums`, `aPackDeclaresItsToolMaximumsInTheFrontMatter`, `anUnknownToolOrAZeroMinimumIsRefused`, `aBadMaximumIsRefusedUnderItsOwnKey`, `aMinimumWrittenAsALongIsAWholeNumber`, `noPacksOnTheClasspathStopsStartup`, `aPackWithoutAModelRoleOrAUsableSystemPromptIsRefused`, `aPackShipsExactlyTheSkillFilesItLists`, `aPacksDirectoryIsFoundByItsIdAndAManifestWithoutOneIsPassedOver`, `aManifestWithoutAnIdIsNamedByItsDirectory`, `anUnknownKeyAtTheTopOfTheFrontMatterIsRefused`, `aSearchToolTheLongTermBlockAsksForIsListedOnceAndBlankNamesAreDropped`, `withoutAMemoriesBlockAPackReadsNothing`, `aClasspathThatCannotBeScannedOrAManifestThatCannotBeLocatedOrReadIsRefused`, `skillsThatCannotBeListedOrNamedAreRefusedAndOnesThatCannotBeReadArePassedOver`.
