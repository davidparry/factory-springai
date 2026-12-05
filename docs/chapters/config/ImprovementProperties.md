# ImprovementProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ImprovementProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ImprovementProperties.java).

## The type

How long a finished pass's replay is kept, and whether a code or configuration judgment opens a remote pull request. A local branch is created either way. The replay backend is `factory.improvement.backend`, not this type.

Annotations: `@ConfigurationProperties("factory.improvement")`.

Public surface:

- `int getRetentionDays()`
- `void setRetentionDays(int retentionDays)`
- `boolean isEnabled()`: The worker thread starts when this is true.
- `void setEnabled(boolean enabled)`
- `Git getGit()`
- `Duration retention()`

Nested class `ImprovementProperties.Git`: A remote pull request is opened only when `enabled` and the token secret resolves.

- `boolean isEnabled()`
- `void setEnabled(boolean enabled)`
- `String getRepository()`
- `void setRepository(String repository)`
- `String getBase()`
- `void setBase(String base)`
- `String getTokenSecret()`
- `void setTokenSecret(String tokenSecret)`
- `String getWorkspace()`
- `void setWorkspace(String workspace)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ImprovementProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ImprovementProperties` responsible for?
2. Which methods does `ImprovementProperties` expose?
3. What does the test `aReplayIsKeptNinetyDaysUnlessSetOtherwise` cover?

### Answers

1. How long a finished pass's replay is kept, and whether a code or configuration judgment opens a remote pull request.
2. `getRetentionDays`, `setRetentionDays`, `isEnabled`, `setEnabled`, `getGit`, `retention`.
3. `aReplayIsKeptNinetyDaysUnlessSetOtherwise` in [factory-core/src/test/java/com/davidparry/factory/config/ImprovementPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ImprovementPropertiesTest.java) is the first test of `ImprovementProperties`. It exercises the behavior named by that method: a replay is kept ninety days unless set otherwise.
