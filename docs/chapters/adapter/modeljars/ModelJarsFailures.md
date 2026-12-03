# ModelJarsFailures

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsFailures.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsFailures.java).

## The type

What a ModelJars failure means to a step, and the JVM flags inference needs. A name no marker on the classpath matches is `not-found`, and weights that could not be downloaded, installed or read are `provider-unreachable`, worth another try; any other ModelJars error, a SHA-256 mismatch included, is `provider-unavailable`. An argument error the models libraries throw for a prompt past the window is `context-budget`.

Package-private and protected members:

- `String NOT_FOUND = "No ModelJar matched "`: How ModelJars begins its error for a name no marker on the classpath has.
- `List<String> JVM_FLAGS`: The flags inference needs, on the java command line or in `JDK_JAVA_OPTIONS`.
- `static List<String> missingJvmFlags()`: The `JVM_FLAGS` this JVM started without.
- `static Optional<StepFailure> classify(Throwable error)`: What `error` means to a step, or nothing when it is not a ModelJars failure.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **ModelJars.** Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and record the chat templates it was qualified with. ModelJarsCatalog reads the markers on the classpath, which loads no weights. ModelJarsChatModel opens a model through ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsDecisions opens one through ModelJars.openDecisionRuntime; on first use either downloads the weights into ~/.modeljars/cache and checks them against the marker's SHA-256. ModelJarsFailures uses `ModelJarException` in this file.

## Training

1. What is `ModelJarsFailures` responsible for?
2. Which package-private or protected methods does `ModelJarsFailures` declare?
3. What does the test `theFlagsMissingAreTheOnesThisJvmStartedWithout` cover?

### Answers

1. What a ModelJars failure means to a step, and the JVM flags inference needs.
2. `missingJvmFlags`, `classify`.
3. `theFlagsMissingAreTheOnesThisJvmStartedWithout` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsFailuresTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsFailuresTest.java) is the first test of `ModelJarsFailures`. It exercises the behavior named by that method: the flags missing are the ones this jvm started without. Other tests in that file: `aNameWithoutAMarkerIsAMissingModel`, `weightsThatCouldNotBeDownloadedOrVerifiedAreWorthAnotherTry`, `anythingElseModelJarsRefusesIsAProviderThatCannotServeTheModel`, `aPromptPastTheWindowTheModelOpenedWithDoesNotFit`, `anArgumentErrorIsAnOverflowOnlyWhenTheModelsLibrariesSaySo`.
