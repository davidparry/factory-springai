# ApplicationSources

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/ApplicationSources.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/ApplicationSources.java).

## The type

Reads the application a run points at, without writing to it and without a credential. A local directory is read in place. A public git URL is cloned shallowly into a cache under the process temporary directory, which is not the improvement git workspace, with credential helpers and token variables cleared. A private URL, a missing locator, or a tree with no recognized build manifest is reported and not opened for a model.

Public surface:

- `String NO_APPLICATION = "no-application"`: The run named no application.
- `String UNRECOGNIZED = "unrecognized-application"`: The tree has no recognized build manifest.
- `String PRIVATE = "private-application"`: The locator needs a credential, or the public clone failed.
- `ApplicationSources()`
- `SurveyResult survey(String locator)`: The survey of `locator`, or why it cannot be read.

Nested interface `ApplicationSources.SurveyResult`: A survey that can be shown to the model, or a reason the step asks a person instead.

Nested record `SurveyResult.Ready`: The tree declared a build.

- `Ready(ApplicationSurvey survey, Path root)`

Nested record `SurveyResult.Blocked`: `reason` is why no model is asked.

- `Blocked(String reason)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK XML.** The JDK's XML parser. ApplicationSources reads a Maven POM with external entities and schemas turned off, and takes the project's name, language version and dependencies from its elements. ApplicationSources uses `Element` in this file.

## Training

1. What is `ApplicationSources` responsible for?
2. Which methods does `ApplicationSources` expose?
3. What does the test `aMavenTreeNamesItsBuildLanguageToolchainDependenciesAndEntryPoint` cover?

### Answers

1. Reads the application a run points at, without writing to it and without a credential.
2. `survey`.
3. `aMavenTreeNamesItsBuildLanguageToolchainDependenciesAndEntryPoint` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/ApplicationSourcesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/ApplicationSourcesTest.java) is the first test of `ApplicationSources`. It exercises the behavior named by that method: a maven tree names its build language toolchain dependencies and entry point. Other tests in that file: `eachRecognizedManifestIsReadAndSeveralAreJoined`, `aMissingLocatorAnUnrecognizedTreeAndAPrivateUrlAreNotOpened`, `aPublicFileUrlIsClonedShallowlyWithoutAToken`, `theCloneCommandClearsCredentialHelpersAndTokenVariables`.
