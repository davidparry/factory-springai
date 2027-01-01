# BackendBootIT

Integration suite in `factory-app`, package `com.davidparry.factory.backend`. Source: [factory-app/src/integration/java/com/davidparry/factory/backend/BackendBootIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/backend/BackendBootIT.java).

## The suite

The app itself on each backend that holds memory, on one mix of backends, and on the production `jdbc`, `redis`, `obsidian` and `cloudfoundry` profiles as they are written. Each boot runs against the backend's own container or emulator, reads the backend each component uses from `/actuator/info`, and round-trips a board write through the port the agents use. Every model provider refuses connections, so nothing leaves the machine.

Annotations: `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.

Tests:

- `shortTermMemoryIsOnRedisAndLongTermMemoryStaysOnPostgres`: Short term memory is on redis and long term memory stays on postgres.
- `aBoardWriteRoundTripsOnRedis`: A board write round trips on redis.
- `longTermMemoryAndEpisodesAreInTheVaultAndTheRestOnRedis`: Long term memory and episodes are in the vault and the rest on redis.
- `jdbcIsLeftIdleBecauseNoMemoryPartIsLeftOnIt`: Jdbc is left idle because no memory part is left on it.
- `aSavedPropositionBecomesANoteInTheVault`: A saved proposition becomes a note in the vault.
- `aBoardWriteRoundTripsOnRedis`: A board write round trips on redis.
- `everyPartThatHoldsStateIsOnTheServiceItsBindingNames`: Every part that holds state is on the service its binding names.
- `theAdminTokenIsTheFactoryAdminBindings`: Without a token the app does not start, and the manifest binds factory-admin to give it one.
- `theRunTokenIsTheFactoryAdminBindings`: Without a run token the app does not start, and the same binding gives it one.
- `theManifestsHealthChecksAnswerUp`: The paths ops/cloudfoundry/manifest.yml gives Cloud Foundry's liveness and readiness checks.
- `aRequirementSentOnKafkaIsWrittenToTheBoardOnRedisAndAnsweredOnKafka`: A requirement sent on kafka is written to the board on redis and answered on kafka.
- `infoNamesTheReleaseTheInstanceRuns`: Info names the release the instance runs.
- `isRefusedBecauseNothingWouldKeepTheBoard`: Is refused because nothing would keep the board.
- `eachComponentRunsOnTheBackendItNames`: Each component runs on the backend it names.
- `aBoardWriteRoundTripsOnMongodb`: A board write round trips on mongodb.
- `aContextLockIsHeldInRedisWhileItsWorkRuns`: A context lock is held in redis while its work runs.
- `aRequirementSentOnKafkaIsWrittenToTheBoardAndAnsweredOnKafka`: The app's own poller takes the message off Kafka and writes it to the board on MongoDB.
- `everyMemoryPartRunsOnTheBackend`: Every memory part runs on the backend.
- `aBoardWriteRoundTrips`: A board write round trips.

Helpers it uses:

- [CosmosOnFloci](../../../../factory-app/src/integration/java/com/davidparry/factory/backend/CosmosOnFloci.java): The Cosmos account for `BackendBootIT`'s Cosmos boot.
- [TestImages](../../testsupport/TestImages.md): Every container image used by the test suites, pinned in one place.
- [TrustedCertificates](../../testsupport/TrustedCertificates.md): An emulator's self-signed certificate added to the JVM's default trust store, next to the JDK's own CAs, so a client that only takes the default trust store, such as the Cosmos DB SDK, verifies the emulator the way it verifies Azure.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `BackendBootIT` prove?
2. Which tests does `BackendBootIT` run?
3. How do you run `BackendBootIT`?

### Answers

1. The app itself on each backend that holds memory, on one mix of backends, and on the production `jdbc`, `redis`, `obsidian` and `cloudfoundry` profiles as they are written.
2. `shortTermMemoryIsOnRedisAndLongTermMemoryStaysOnPostgres`, `aBoardWriteRoundTripsOnRedis`, `longTermMemoryAndEpisodesAreInTheVaultAndTheRestOnRedis`, `jdbcIsLeftIdleBecauseNoMemoryPartIsLeftOnIt`, `aSavedPropositionBecomesANoteInTheVault`, `aBoardWriteRoundTripsOnRedis`, `everyPartThatHoldsStateIsOnTheServiceItsBindingNames`, `theAdminTokenIsTheFactoryAdminBindings`, `theRunTokenIsTheFactoryAdminBindings`, `theManifestsHealthChecksAnswerUp`, `aRequirementSentOnKafkaIsWrittenToTheBoardOnRedisAndAnsweredOnKafka`, `infoNamesTheReleaseTheInstanceRuns`, `isRefusedBecauseNothingWouldKeepTheBoard`, `eachComponentRunsOnTheBackendItNames`, `aBoardWriteRoundTripsOnMongodb`, `aContextLockIsHeldInRedisWhileItsWorkRuns`, `aRequirementSentOnKafkaIsWrittenToTheBoardAndAnsweredOnKafka`, `everyMemoryPartRunsOnTheBackend`, `aBoardWriteRoundTrips`.
3. every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.
