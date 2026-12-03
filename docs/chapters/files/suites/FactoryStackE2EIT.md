# FactoryStackE2EIT

Integration suite in `factory-app`, package `com.davidparry.factory.e2e`. Source: [factory-app/src/integration/java/com/davidparry/factory/e2e/FactoryStackE2EIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/FactoryStackE2EIT.java).

## The suite

The E2E suite: the application on the `-Dstack` stack's profiles, with every backend it selects in a container (an Obsidian vault in a fresh folder), and a real Prometheus loading the repository's own `ops/prometheus` configuration. The tests are the same on every stack; only `E2EStack` knows which backends are underneath, and a `StoreProbe` and `SpendProbe` read each one back with its own client, or through the application's own adapters for what it keeps in its process. The model providers are refused, so no request leaves the machine; the factory's agent runs on scripted models.

Annotations: `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = { "factory.hitl.inboxes.local.type=memory", "embabel.models.decision.roles.screen=" + ScriptedScreen.NAME })`, `@ActiveProfiles(resolver = E2EStack.Profiles.class)`, `@Import({ ScriptedModels.class, E2EStack.Beans.class, FactoryStackE2EIT.Screen.class, FixtureHumanRules.Beans.class })`, `@DirtiesContext`, `@Timeout(value = 3, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.

Tests:

- `theApplicationReportsItsStackOverHttp`: The application reports its stack over http.
- `prometheusScrapesTheApplicationOnThisStack`: Prometheus scrapes the application on this stack.
- `theAlertRulesPassTheirPromtoolTestsAndLoad`: The repository's alerting rules pass their promtool unit tests on the Prometheus that scrapes the application, and that server evaluates every alert in the file without an error.
- `aRunLeavesEachMemoryLevelInTheStacksBackends`: A run with a memory context leaves each level in this stack's backends: Embabel's snapshot of the run on the board backend, while it waits for an answer and once it completes; the answer, promoted into the context, on the context backend; and the answer and the verdict as DICE propositions on the long-term backend.
- `aGoldenCasePassesOnTheScriptedReadinessStep`: A golden case passes on the scripted readiness step.
- `aQueuedRunWithAContextIsJudgedAnsweredAndRemembered`: A run sent through the stack's intake, carrying a memory context: the readiness step asks a question, the answer resumes the run through design and traceability, and completion leaves the answer in the context and in long-term memory.
- `aPoisonedRequirementsMessageEscalatesWithoutAModelCall`: A poisoned requirements message escalates without a model call.
- `requirementsTheScreensModelRefusesEscalateBeforeAnyAgentReadsThem`: Requirements the screen's model refuses come off the stack's queue and escalate with the reason, before any step's model reads them: an instruction to the model that no listed phrase catches, a request to do harm, and a request for something the readiness step does not accept.
- `anAnswerTheScreensModelRefusesEscalatesTheWaitingRun`: An answer a person sends is screened before the run it resumes reads it.
- `aStepThatFailsVerificationThreeTimesWaitsForAPersonWhoseAnswerResumesTheRun`: A person in the loop on this stack.
- `awsRefusesARequestSignedWithAnotherKey`: Floci checks signatures as AWS does, so the application's own calls passing means they are signed right.
- `aFixtureSecretIsResolvedAndAMissingOneFails`: A fixture secret is resolved and a missing one fails.

Helpers it uses:

- [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java): Which backends this E2E run puts the application on, chosen by `-Dstack` (default `aws`).
- [KafkaBoardEvents](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/KafkaBoardEvents.java): The board events topic as a downstream consumer reads it, from the start, in a group of its own.
- [NoticeInbox](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/NoticeInbox.java): A subscriber of its own to the status topic, as a downstream service would be: a fresh queue, subscription or consumer group, so no other test or run takes its notices.
- [RepositoryFiles](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/RepositoryFiles.java): The repository's own files, such as `ops/`, which sits above the module directory Maven runs the tests from.
- [SpendProbe](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/SpendProbe.java): The spend rows a backend holds, read with its own client.
- [StackContainers](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/StackContainers.java): Every container an E2E stack can need.
- [StoreProbe](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/StoreProbe.java): What a run left in its memory backends, read with each backend's own client rather than the application's adapters, so a test sees the data where production keeps it: the status of the run's process snapshot, the objects a memory context holds, and the propositions filed under a context.
- [TestImages](../../testsupport/TestImages.md): Every container image used by the test suites, pinned in one place.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `FactoryStackE2EIT` prove?
2. Which tests does `FactoryStackE2EIT` run?
3. How do you run `FactoryStackE2EIT`?

### Answers

1. The E2E suite: the application on the `-Dstack` stack's profiles, with every backend it selects in a container (an Obsidian vault in a fresh folder), and a real Prometheus loading the repository's own `ops/prometheus` configuration.
2. `theApplicationReportsItsStackOverHttp`, `prometheusScrapesTheApplicationOnThisStack`, `theAlertRulesPassTheirPromtoolTestsAndLoad`, `aRunLeavesEachMemoryLevelInTheStacksBackends`, `aGoldenCasePassesOnTheScriptedReadinessStep`, `aQueuedRunWithAContextIsJudgedAnsweredAndRemembered`, `aPoisonedRequirementsMessageEscalatesWithoutAModelCall`, `requirementsTheScreensModelRefusesEscalateBeforeAnyAgentReadsThem`, `anAnswerTheScreensModelRefusesEscalatesTheWaitingRun`, `aStepThatFailsVerificationThreeTimesWaitsForAPersonWhoseAnswerResumesTheRun`, `awsRefusesARequestSignedWithAnotherKey`, `aFixtureSecretIsResolvedAndAMissingOneFails`.
3. `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.
