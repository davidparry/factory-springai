# BackendNotPackagedFailureAnalyzer

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/BackendNotPackagedFailureAnalyzer.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/BackendNotPackagedFailureAnalyzer.java).

## The type

Prints a `BackendNotPackagedException` as the setting at fault and the fix, not a stack trace.

Package-private and protected members:

- `protected FailureAnalysis analyze(Throwable rootFailure, BackendNotPackagedException cause)`

Registered as a `FailureAnalyzer` in [META-INF/spring.factories](../../../factory-core/src/main/resources/META-INF/spring.factories).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. BackendNotPackagedFailureAnalyzer extends `AbstractFailureAnalyzer`.

## Training

1. What is `BackendNotPackagedFailureAnalyzer` responsible for?
2. Which package-private or protected methods does `BackendNotPackagedFailureAnalyzer` declare?
3. How is `BackendNotPackagedFailureAnalyzer` registered?

### Answers

1. Prints a `BackendNotPackagedException` as the setting at fault and the fix, not a stack trace.
2. `analyze`.
3. [META-INF/spring.factories](../../../factory-core/src/main/resources/META-INF/spring.factories) in `factory-core` names it, so Spring Boot loads it as a `FailureAnalyzer`.
