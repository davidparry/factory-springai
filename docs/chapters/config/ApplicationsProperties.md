# ApplicationsProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ApplicationsProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ApplicationsProperties.java).

## The type

`factory.applications`: which local directories a run may name, how long a public clone may run, and how many clones the cache keeps. An empty `roots` list allows the process temp directory, which is where a local start and the tests put a tree. The sandbox is always allowed, whether or not it is listed.

Annotations: `@ConfigurationProperties("factory.applications")`.

Public surface:

- `List<String> getRoots()`
- `void setRoots(List<String> roots)`
- `Duration getCloneTimeout()`
- `void setCloneTimeout(Duration cloneTimeout)`
- `int getCacheSize()`
- `void setCacheSize(int cacheSize)`
- `List<Path> rootPaths()`: Configured roots, or none when the default temp directory should stand in.
- `Duration timeout()`
- `int size()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ApplicationsProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ApplicationsProperties` responsible for?
2. Which methods does `ApplicationsProperties` expose?
3. What does the test `emptyRootsAndTheShippedTimeoutsAreTheDefaults` cover?

### Answers

1. `factory.applications`: which local directories a run may name, how long a public clone may run, and how many clones the cache keeps.
2. `getRoots`, `setRoots`, `getCloneTimeout`, `setCloneTimeout`, `getCacheSize`, `setCacheSize`, `rootPaths`, `timeout`, `size`.
3. `emptyRootsAndTheShippedTimeoutsAreTheDefaults` in [factory-core/src/test/java/com/davidparry/factory/config/ApplicationsPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ApplicationsPropertiesTest.java) is the first test of `ApplicationsProperties`. It exercises the behavior named by that method: empty roots and the shipped timeouts are the defaults. Other tests in that file: `blankRootsAndANonPositiveTimeoutOrCacheFallBack`, `theKeysBindUnderFactoryApplications`.
