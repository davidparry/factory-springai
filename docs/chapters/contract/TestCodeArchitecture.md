# TestCodeArchitecture

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/TestCodeArchitecture.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/TestCodeArchitecture.java).

## The type

The rules every technology module and factory-app run over their own tests, integration tests included: only `TestImages` names a container image, and a Redis test takes `TestImages.redisServer()` rather than reading `REDIS`, `VALKEY` or `REDIS_7_0`, so `-Dredis.server` chooses the server for every Redis test. A module's test-code architecture test imports only its own compiled tests, with `ThisModuleTestsOnly`, and runs both rules.

Public surface:

- `ArchRule onlyTestImagesNamesImages`: Because TestImages pins every image, so a version moves in one place and Redis containers follow -Dredis.server.
- `ArchRule redisContainersFollowTheServerSwitch`: Because a Redis container takes TestImages.redisServer(), so -Dredis.server runs every Redis test on the server it names.

Nested class `TestCodeArchitecture.ThisModuleTestsOnly`: Imports only the tests the module under test compiles, its integration tests included.

- `boolean includes(Location location)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **ArchUnit.** Architecture rules run as tests. A module's test picks its classes with @AnalyzeClasses and an ImportOption, and each @ArchTest field holds an ArchRule: what those classes may depend on, call or declare, and the reason a broken rule reports. TestCodeArchitecture uses `DescribedPredicate` in this file.
- **Testcontainers.** Starts the Docker containers integration tests run against, such as the Floci emulators, Postgres, Kafka, Redis, MongoDB and Prometheus. DockerImageName names an image. TestImages pins every image, and TestCodeArchitecture fails a test that names an image or builds a container from a String anywhere else. TestCodeArchitecture uses `GenericContainer` in this file.

## Training

1. What is `TestCodeArchitecture` responsible for?
2. Which rules does `TestCodeArchitecture` hold?
3. What does the test `testsTakingTheirImagesFromTestImagesPassBothRules` cover?

### Answers

1. The rules every technology module and factory-app run over their own tests, integration tests included: only `TestImages` names a container image, and a Redis test takes `TestImages.redisServer()` rather than reading `REDIS`, `VALKEY` or `REDIS_7_0`, so `-Dredis.server` chooses the server for every Redis test.
2. `onlyTestImagesNamesImages`, `redisContainersFollowTheServerSwitch`.
3. `testsTakingTheirImagesFromTestImagesPassBothRules` in [factory-test-contracts/src/test/java/com/davidparry/factory/contract/TestCodeArchitectureTest.java](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/TestCodeArchitectureTest.java) is the first test of `TestCodeArchitecture`. It exercises the behavior named by that method: tests taking their images from test images pass both rules. Other tests in that file: `namingAnImageOutsideTestImagesIsRefused`, `startingAContainerFromAnImageNameIsRefused`, `pinningTheRedisImageIsRefused`, `onlyTheModulesOwnCompiledTestsAreImported`.
