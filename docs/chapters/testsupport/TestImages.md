# TestImages

Package `com.davidparry.factory.testsupport`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/testsupport/TestImages.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/testsupport/TestImages.java).

## The type

Every container image used by the test suites, pinned in one place. A test starts its container from one of these constants, or from `redisServer()` when it needs Redis, and `TestCodeArchitecture` fails a module whose tests name an image anywhere else.

Public surface:

- `DockerImageName FLOCI_AWS`: `floci/floci:nightly-10262026`, for linux/amd64 and linux/arm64.
- `DockerImageName FLOCI_GCP`: `floci/floci-gcp:nightly-10262026`, for linux/amd64 and linux/arm64.
- `DockerImageName FLOCI_AZURE = DockerImageName.parse("floci/floci-az:0.17.0")`: Serves Cosmos DB's SQL API, with transactional batch and patch, natively on Linux and ARM.
- `DockerImageName PROMETHEUS = DockerImageName.parse("prom/prometheus:v3.15.1")`
- `DockerImageName ALERTMANAGER = DockerImageName.parse("prom/alertmanager:v0.34.1")`
- `DockerImageName WIREMOCK = DockerImageName.parse("wiremock/wiremock:4.0.0-beta.41")`
- `DockerImageName POSTGRES = DockerImageName.parse("postgres:18.1")`
- `DockerImageName KAFKA = DockerImageName.parse("apache/kafka:4.2.0")`: The JVM build of the Apache image.
- `DockerImageName REDIS = DockerImageName.parse("redis:8.6.0-alpine")`: 8.4 or later, whose conditional SET and DELEX let Spring Integration's locks skip their Lua fallback.
- `DockerImageName REDIS_7_0 = DockerImageName.parse("redis:7.0.15-alpine")`: Redis 7.0, which managed Redis on GCP, Azure, and AWS still serves.
- `DockerImageName VALKEY = DockerImageName.parse("valkey/valkey:9.2.0-alpine")`: The BSD-licensed fork of Redis, which the Redis module also runs on.
- `DockerImageName MONGODB = DockerImageName.parse("mongo:8.2.2")`: Run it with `withReplicaSet()`: transactions need a replica set.
- `static DockerImageName redisServer()`: The server the Redis tests run on: `REDIS`, `VALKEY` with `-Dredis.server=valkey`, or `REDIS_7_0` with `-Dredis.server=redis-7.0`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Testcontainers.** Starts the Docker containers integration tests run against, such as the Floci emulators, Postgres, Kafka, Redis, MongoDB and Prometheus. DockerImageName names an image. TestImages pins every image, and TestCodeArchitecture fails a test that names an image or builds a container from a String anywhere else. `TestImages.redisServer` uses `DockerImageName`.

## Training

1. What is `TestImages` responsible for?
2. Which methods does `TestImages` expose?
3. What does the test `everyImageIsPinnedToATagOrADigest` cover?

### Answers

1. Every container image used by the test suites, pinned in one place.
2. `redisServer`.
3. `everyImageIsPinnedToATagOrADigest` in [factory-test-contracts/src/test/java/com/davidparry/factory/testsupport/TestImagesTest.java](../../../factory-test-contracts/src/test/java/com/davidparry/factory/testsupport/TestImagesTest.java) is the first test of `TestImages`. It exercises the behavior named by that method: every image is pinned to a tag or a digest. Other tests in that file: `flocisNightlyImagesArePinnedByDigestBecauseTheirTagsCanBePushedAgain`, `theRedisTestsRunOnRedisUnlessValkeyOrSapBtpsRedisIsAskedFor`.
