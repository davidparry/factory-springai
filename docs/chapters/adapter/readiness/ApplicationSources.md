# ApplicationSources

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ApplicationSources.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ApplicationSources.java).

## The type

Reads the application a run points at. A local directory is read in place and nothing is written there, and only when it sits under the sandbox or a configured root. A session directory is the folder named by the session id under the sandbox: its checkouts are the immediate child directories, and a build file in one of those is the application. A public https URL whose host resolves only to public addresses is shallow-cloned into `cache`, which is not the improvement workspace, with no token and no credential helper. A private remote, a missing locator, a path outside the roots, a host that is not public, a symlink that leaves the tree, or a tree with no recognized build file is a reason to ask a person, and the model is not called.

Public surface:

- `ApplicationSources(Path cache, Path sandbox, List<Path> roots, HostResolver resolver, Duration cloneTimeout, int cacheSize)`: `roots` are the directories a local path may sit under, besides `sandbox`, which is always allowed.
- `static ApplicationReader reader()`: The reader a unit test uses: clones land in the process temp directory, and that directory is a root.
- `ApplicationRead read(String locator)`
- `Path directory(String locator)`: The confined directory `locator` names: a local tree under the allowed roots, or a public clone in the cache.
- `static InetAddress[] resolve(String host)`

Nested interface `ApplicationSources.HostResolver`: Resolves a host name.

- `InetAddress[] resolve(String host)`

## Training

1. What is `ApplicationSources` responsible for?
2. Which methods does `ApplicationSources` expose?
3. What does the test `aMavenTreeIsReadInPlaceAndNothingIsWrittenThere` cover?

### Answers

1. Reads the application a run points at.
2. `reader`, `read`, `directory`, `resolve`.
3. `aMavenTreeIsReadInPlaceAndNothingIsWrittenThere` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ApplicationSourcesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ApplicationSourcesTest.java) is the first test of `ApplicationSources`. It exercises the behavior named by that method: a maven tree is read in place and nothing is written there. Other tests in that file: `otherManifestsAreRecordedWithoutPreferringOne`, `aSessionDirectoryIsTheCheckoutInsideIt`, `everyCheckoutInASessionDirectoryIsOneSurvey`, `aDirectoryThatCannotBeListedHasNoCheckout`, `aMissingLocatorAnUnrecognizedTreeAndAPrivateUrlDoNotOpenAnything`, `aPublicCloneUsesNoTokenAndAFailedCloneDoesNotCallFurther`, `anInterruptedCloneStops`, `anUnreadableFileIsRecordedAsEmpty`, `aCachedCloneIsReadAgainAndOddManifestsAreStillNamed`, `anUnreadableDirectoryStillNamesTheBuildFile`, `aDirectoryOutsideTheRootsAndALinkThatLeavesTheTreeAreRefused`, `aHostThatIsNotPublicIsNotCloned`, `aCloneKeepsOnlyTheAllowlistedEnvironmentAndTheCacheDropsTheOldest`.
