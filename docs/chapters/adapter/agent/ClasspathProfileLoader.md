# ClasspathProfileLoader

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ClasspathProfileLoader.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ClasspathProfileLoader.java).

## The type

Reads the profile the factory composes its agents with from the classpath, where git publishes it with the code: the factory's defaults in `profiles/factory.yml`, and the overlay of the project the factory serves in `profiles/projects/<project>.yml`. Each file is a list of `rules`, bound like a pack's front matter, so a key nothing reads is refused rather than ignored. A missing file, a rule that is not whole, and the conflicts `ProfileCompiler` finds all fail startup.

Public surface:

- `ClasspathProfileLoader(ResourceLoader resources, ProfileCompiler compiler)`
- `CompiledProfile load(String project)`: The defaults with `project`'s overlay laid on them; the defaults alone when it is blank.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `ClasspathProfileLoader` constructor takes `ResourceLoader`.
- **SnakeYAML.** Parses YAML into maps and lists: an agent pack's front matter and the model profile seeds. YamlBinding then binds the maps to records. ClasspathProfileLoader uses `Yaml` in this file.

## Training

1. What is `ClasspathProfileLoader` responsible for?
2. Which methods does `ClasspathProfileLoader` expose?
3. What does the test `theShippedDefaultsBindEachGuardedAgentToItsGuardAndSendNoModelAWord` cover?

### Answers

1. Reads the profile the factory composes its agents with from the classpath, where git publishes it with the code: the factory's defaults in `profiles/factory.yml`, and the overlay of the project the factory serves in `profiles/projects/<project>.yml`.
2. `load`.
3. `theShippedDefaultsBindEachGuardedAgentToItsGuardAndSendNoModelAWord` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ClasspathProfileLoaderTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ClasspathProfileLoaderTest.java) is the first test of `ClasspathProfileLoader`. It exercises the behavior named by that method: the shipped defaults bind each guarded agent to its guard and send no model a word. Other tests in that file: `aProjectsOverlayIsLaidOnTheDefaults`, `aBlankProjectIsTheDefaultsAlone`, `aProjectThatIsNotLowercaseWordsIsRefusedSoItReachesNoOtherDirectory`, `aMissingDefaultsFileOrOverlayIsRefused`, `aFileWithoutRulesHoldsNone`, `namesAreTrimmedAndBlankOnesDropped`, `anOverlayThatWeakensADefaultStopsStartup`, `aFileThatIsNotAMappingIsRefused`, `aKeyNothingReadsIsRefusedRatherThanIgnored`, `aRuleThatIsNotAMappingOrHasAnUnknownKindIsRefused`, `aRuleWithoutAKindOrThatIsNotWholeIsRefused`, `theLoaderIsGivenWhereToReadAndHowToCompile`.
