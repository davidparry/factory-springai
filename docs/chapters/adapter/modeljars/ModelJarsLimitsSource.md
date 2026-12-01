# ModelJarsLimitsSource

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsLimitsSource.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsLimitsSource.java).

## The type

What a model's marker records, read without a network call: its context length, its capabilities, its coordinate and the SHA-256 of its weights. ModelJars publishes no output limit and lists no thinking capability, so `thinking` is reported for a model whose templates `think` can switch.

Public surface:

- `ModelProvider provider()`
- `Optional<DiscoveredLimits> discover(String model)`: The limits recorded by the marker whose full coordinate is `model`; for an alias, another version or a name no marker has, it throws the error ModelJars throws for a missing marker, which reads as a missing model.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **ModelJars.** Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and record the chat templates it was qualified with. ModelJarsCatalog reads the markers on the classpath, which loads no weights. ModelJarsChatModel opens a model through ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsScreenModel opens one through ModelJars.openDecisionRuntime; on first use either downloads the weights into ~/.modeljars/cache and checks them against the marker's SHA-256. ModelJarsLimitsSource uses `ModelJarDescriptor` in this file.

## Training

1. What is `ModelJarsLimitsSource` responsible for?
2. Which methods does `ModelJarsLimitsSource` expose?
3. What does the test `theMarkerGivesTheWindowCapabilitiesCoordinateAndDigest` cover?

### Answers

1. What a model's marker records, read without a network call: its context length, its capabilities, its coordinate and the SHA-256 of its weights.
2. `provider`, `discover`.
3. `theMarkerGivesTheWindowCapabilitiesCoordinateAndDigest` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsLimitsSourceTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsLimitsSourceTest.java) is the first test of `ModelJarsLimitsSource`. It exercises the behavior named by that method: the marker gives the window capabilities coordinate and digest. Other tests in that file: `eachPackagedCandidateSwitchesThinkingAndListsWhetherItCallsTools`, `aModelWhoseTemplatesCannotSwitchListsNoThinking`, `aNameWithoutAMarkerFailsAsModelJarsDoesForAMissingModel`.
