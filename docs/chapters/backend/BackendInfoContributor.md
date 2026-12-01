# BackendInfoContributor

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/BackendInfoContributor.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/BackendInfoContributor.java).

## The type

Adds `factory` to `/actuator/info`: the packaged backend modules under `modules`, and under `backends` the backend each component uses, or the list of event publishers.

Public surface:

- `BackendInfoContributor(BackendSelection selection, FactoryModules modules)`
- `void contribute(Info.Builder builder)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. BackendInfoContributor implements `InfoContributor`.

## Training

1. What is `BackendInfoContributor` responsible for?
2. Which methods does `BackendInfoContributor` expose?
3. What does the test `namesThePackagedModulesAndEachComponentsBackend` cover?

### Answers

1. Adds `factory` to `/actuator/info`: the packaged backend modules under `modules`, and under `backends` the backend each component uses, or the list of event publishers.
2. `contribute`.
3. `namesThePackagedModulesAndEachComponentsBackend` in [factory-core/src/test/java/com/davidparry/factory/backend/BackendInfoContributorTest.java](../../../factory-core/src/test/java/com/davidparry/factory/backend/BackendInfoContributorTest.java) is the first test of `BackendInfoContributor`. It exercises the behavior named by that method: names the packaged modules and each components backend.
