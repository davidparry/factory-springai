# ClasspathAgentPackLoader

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoader.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoader.java).

## The type

Loads every agent pack on the classpath, each `agents/<pack>/agent.md` with its sibling `system.md` and the `skills/*.md` files it lists, as an `AgentPack` composed with the factory's `CompiledProfile`. Optional `mcp-tools` names MCP tools from a server other than the factory's own. A pack without an `id`, a `model-role` or a non-blank `system.md`, a pack whose `scope` is blank, a listed skill without its file, a skill file the pack does not list, a profile rule for an agent no pack defines, and a classpath without any pack all fail startup.

Annotations: `@Component`.

Public surface:

- `ClasspathAgentPackLoader(ResourceLoader resourceLoader)`: Packs composed with no profile, so each prompt is its pack's alone.
- `ClasspathAgentPackLoader(ResourceLoader resourceLoader, CompiledProfile profile)`
- `Optional<String> packDirectory(AgentId id)`: The repository directory of the pack with `id`, such as `agents/readiness/`, or empty when no pack has that id.
- `Map<String, String> packSources(AgentId id)`: The existing, editable classpath files of a pack, including the original skill front matter.
- `List<AgentPack> load()`: Every pack on the classpath, sorted by agent id, each composed with the profile.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `ClasspathAgentPackLoader` constructor takes `ResourceLoader`.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ClasspathAgentPackLoader uses `ApplicationConversionService` in this file.

## Training

1. What is `ClasspathAgentPackLoader` responsible for?
2. Which methods does `ClasspathAgentPackLoader` expose?
3. What does the test `theTestingPacksReadTheProjectAndTheUnitTestsAskAPersonToRunWhatThisHostCouldNot` cover?

### Answers

1. Loads every agent pack on the classpath, each `agents/<pack>/agent.md` with its sibling `system.md` and the `skills/*.md` files it lists, as an `AgentPack` composed with the factory's `CompiledProfile`.
2. `packDirectory`, `packSources`, `load`.
3. `theTestingPacksReadTheProjectAndTheUnitTestsAskAPersonToRunWhatThisHostCouldNot` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoaderTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoaderTest.java): The testing packs read the requirements and the project facts, and wait for how this product builds and tests to be composed. Only the setup and the unit tests ask a person when they fail, and only the unit tests when this host could not run them. Other tests in that file: `loadsTheReadinessAndDesignComponentPacksFromTheClasspath`, `theReviewReadsTheDesignAndAsksAPersonAboutAFinalReviewThatStillAsksForChanges`, `onlyARequirementBlockerAsksForAPersonsCorrectionAndCannotBeApproved`, `independentDeliveryJudgesCiteObservedEvidenceAndTheBuildHasNoPack`, `theDesignReviewReadsTheRequirementsAndAsksAPersonAboutAFinalReviewThatStillAsksForChanges`, `theReadinessPackAloneSaysWhatItAccepts`, `aBlankScopeIsRefusedRatherThanReadAsNone`, `aLongTermBlockNamesItsScopeAndEagerOrderAndUnsetValuesTakeTheDefaults`, `aLongTermBlockWithAnUnknownKeyTypeOrOrderOrNoTopicIsRefused`, `aReadItemMayNameItsPriorityAndOrderAndAPlainNameIsPreferredNewestFirst`, `aReadItemWithAnUnknownPriorityOrKeyIsRefused`, `aSliceListedUnderBothReadAndReadAllIsRefused`, `anLlmBlockSetsWhatTheAgentAsksOfItsModelAndThePacksShippedSetNone`, `anLlmBlockWithAnUnknownKeyOrAValueOfTheWrongKindIsRefused`, `aMisspeltMemoriesKeyIsRefusedRatherThanIgnored`, `keysAreRelaxedTheWayApplicationYmlKeysAre`, `toolMinimumsBindAndAMissingMapIsNone`, `toolMaximumsBindBesideTheMinimums`, `aPackDeclaresItsToolMaximumsInTheFrontMatter`, `anUnknownToolOrAZeroMinimumIsRefused`, `aBadMaximumIsRefusedUnderItsOwnKey`, `aMinimumWrittenAsALongIsAWholeNumber`, `noPacksOnTheClasspathStopsStartup`, `aPackWithoutAModelRoleOrAUsableSystemPromptIsRefused`, `aPackShipsExactlyTheSkillFilesItLists`, `aPacksDirectoryIsFoundByItsIdAndAManifestWithoutOneIsPassedOver`, `aManifestWithoutAnIdIsNamedByItsDirectory`, `anUnknownKeyAtTheTopOfTheFrontMatterIsRefused`, `aPackSaysItsContractVersionAndTheChecksItRequiresAndBlankNamesAreDropped`, `aContractBelowVersionOneOrNamingACheckBadlyIsRefused`, `anEpisodesBlockShowsThreeEpisodesUnlessItSetsAnotherLimitOfAtLeastOne`, `aStagedBlockIsMarkedSoAndAStagedLongTermBlockAddsNoSearchTool`, `everyPackIsComposedWithTheProfileWhoseRulesMayNameOnlyAgentsAPackDefines`, `aSearchToolTheLongTermBlockAsksForIsListedOnceAndBlankNamesAreDropped`, `mcpToolsAreOptionalAndBlankNamesAreDropped`, `autoApproveDefaultsToTrueAndAPackMayTurnItOff`, `withoutAMemoriesBlockAPackReadsNothing`, `aClasspathThatCannotBeScannedOrAManifestThatCannotBeLocatedOrReadIsRefused`, `skillsThatCannotBeListedOrNamedAreRefusedAndOnesThatCannotBeReadArePassedOver`.
