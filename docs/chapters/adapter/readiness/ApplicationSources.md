# ApplicationSources

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ApplicationSources.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ApplicationSources.java).

## The type

Reads the application a run points at. A local directory is read in place and nothing is written there. A session directory is the folder named by the session id under the sandbox: its checkouts are the immediate child directories, and a build file in one of those is the application. A public https URL is shallow-cloned into `cache`, which is not the improvement workspace, with no token and no credential helper. A private remote, a missing locator, or a tree with no recognized build file is a reason to ask a person, and the model is not called.

Public surface:

- `static ApplicationRead read(ApplicationLocator locator, Path cache)`: Reads `locator`.
- `static ApplicationReader reader()`: The reader a run uses.

## Training

1. What is `ApplicationSources` responsible for?
2. Which methods does `ApplicationSources` expose?
3. What does the test `aMavenTreeIsReadInPlaceAndNothingIsWrittenThere` cover?

### Answers

1. Reads the application a run points at.
2. `read`, `reader`.
3. `aMavenTreeIsReadInPlaceAndNothingIsWrittenThere` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ApplicationSourcesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ApplicationSourcesTest.java) is the first test of `ApplicationSources`. It exercises the behavior named by that method: a maven tree is read in place and nothing is written there. Other tests in that file: `otherManifestsAreRecordedWithoutPreferringOne`, `aSessionDirectoryIsTheCheckoutInsideIt`, `everyCheckoutInASessionDirectoryIsOneSurvey`, `aDirectoryThatCannotBeListedHasNoCheckout`, `aMissingLocatorAnUnrecognizedTreeAndAPrivateUrlDoNotOpenAnything`, `aPublicCloneUsesNoTokenAndAFailedCloneDoesNotCallFurther`, `anInterruptedCloneStops`, `anUnreadableFileIsRecordedAsEmpty`, `aCachedCloneIsReadAgainAndOddManifestsAreStillNamed`, `anUnreadableDirectoryStillNamesTheBuildFile`.
