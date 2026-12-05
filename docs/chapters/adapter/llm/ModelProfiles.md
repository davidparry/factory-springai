# ModelProfiles

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelProfiles.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelProfiles.java).

## The type

The profile of every model a role may run on: seeds from `models/profiles.yml`, with `factory.models.profiles` overriding them field by field. Each seed binds onto `ModelProfileOverride` as an override does, so both take the same keys and values.

Public surface:

- `String SEEDS = "classpath:models/profiles.yml"`
- `ModelProfiles(Map<String, ModelProfile> profiles)`
- `static ModelProfiles load(Resource seeds, Map<String, ModelProfileOverride> overrides)`
- `Optional<ModelProfile> find(String model)`
- `ModelProfile require(String model)`
- `Set<String> models()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `ModelProfiles.load` uses `Resource`.
- **SnakeYAML.** Parses YAML into maps and lists: an agent pack's front matter and the model profile seeds. YamlBinding then binds the maps to records. ModelProfiles uses `Yaml` in this file.

## Training

1. What is `ModelProfiles` responsible for?
2. Which methods does `ModelProfiles` expose?
3. What does the test `theSeedsDescribeEveryConfiguredModel` cover?

### Answers

1. The profile of every model a role may run on: seeds from `models/profiles.yml`, with `factory.models.profiles` overriding them field by field.
2. `load`, `find`, `require`, `models`.
3. `theSeedsDescribeEveryConfiguredModel` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelProfilesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelProfilesTest.java) is the first test of `ModelProfiles`. It exercises the behavior named by that method: the seeds describe every configured model. Other tests in that file: `theSeedsPriceEveryModelAndTheLocalOnesAreFree`, `theSeedsPriceTheCacheOfEveryCloudModel`, `anOverrideCanRepriceOneSideOfAModel`, `anOverrideChangesOnlyTheFieldsItNames`, `everyTaggedSeedPinsTheBuildItsTagServesToday`, `anOverrideRepinsABuild`, `anUnseededModelMustBeDescribedInFull`, `aFullOverrideAddsAModel`, `aModelWithoutAProfileNamesWhereToAddOne`, `refusesUnknownOrMistypedSeedKeys`, `seedKeysAreRelaxedAsTheirOverridesAreAndAnEmptyEntryStillNeedsItsLimits`, `emptySeedsAreAllowedAndMissingOnesAreNot`, `seedsThatCannotBeReadFailAndNoOverridesKeepsTheSeeds`.
