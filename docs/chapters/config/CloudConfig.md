# CloudConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/CloudConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/CloudConfig.java).

## The type

The run's intake, notices, archive and secret source, the `InputScreen` for text sent to the factory, and the `IntakePump` that turns each intake message into a run's start or answer. With a `local` backend the intake and notices stay in this process, nothing is archived and secrets come from the process environment; any other backend's module supplies a `MessageQueue` and `MessageTopic`, an `ObjectStore` or a `SecretReader`, and the same wrapper here turns it into what the domain uses. An `IntakePoller` drains the queue only when messages use a backend other than `local`. The screen asks the decision service `embabel.models.decision.roles.screen` names: the `PhraseDecisions` here, or one the `screen` backend's module supplies.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(CloudProperties.class)`.

Beans:

- `InputScreen inputScreen(AgentPacks packs, ObjectProvider<ScreenListener> listeners, String backend)`: Screens the requirements and every answer a person gives before any agent reads them; a refusal escalates the run.
- `PhraseDecisions phraseDecisions()` when `@ConditionalOnBackend(component = BackendComponent.SCREEN, value = PhraseDecisions.NAME)`: The screen's decision service when `factory.screen.backend` is `phrases`.
- `IntakeCodec intakeCodec(JsonMapper json)`
- `NoticeCodec noticeCodec(JsonMapper json)`
- `RunIntake localIntake()` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "local")`
- `RunIntake queueIntake(MessageQueue queue, IntakeCodec codec)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "!local")`
- `RunNotice localNotice()` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "local")`
- `RunNotice topicNotice(MessageTopic topic, NoticeCodec codec)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "!local")`
- `RunArchive localArchive()` when `@ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "local")`: Keeps nothing: the board itself is the record of a local run.
- `RunArchive objectArchive(ObjectStore objects, CloudProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "!local")`: One object per work in `factory.archive.bucket`, keyed by the work id.
- `SecretSource localSecrets()` when `@ConditionalOnBackend(component = BackendComponent.SECRETS, value = "local")`: Reads each secret from the process environment.
- `SecretSource storedSecrets(SecretReader reader)` when `@ConditionalOnBackend(component = BackendComponent.SECRETS, value = "!local")`: Resolves each named secret through the module's `SecretReader`.
- `Sleeper sleeper()`: Pauses the calling thread, for the intake poller's waits and the inbox notifier's retries.
- `IntakePump intakePump(RunIntake intake, Runs runs, GovernanceProperties governance)`
- `IntakePoller intakePoller(IntakePump pump, Sleeper sleeper)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "!local")`: Drains the intake queue on one daemon thread; a `local` intake has no poller.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. CloudConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. CloudConfig uses `EnableConfigurationProperties` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. CloudConfig uses `JsonMapper` in this file.

## Training

1. What is `CloudConfig` responsible for?
2. Which beans does `CloudConfig` define?
3. What does the test `aStoredArchiveKeepsRunsInTheConfiguredBucket` cover?

### Answers

1. The run's intake, notices, archive and secret source, the `InputScreen` for text sent to the factory, and the `IntakePump` that turns each intake message into a run's start or answer.
2. `inputScreen`, `phraseDecisions`, `intakeCodec`, `noticeCodec`, `localIntake`, `queueIntake`, `localNotice`, `topicNotice`, `localArchive`, `objectArchive`, `localSecrets`, `storedSecrets`, `sleeper`, `intakePump`, `intakePoller`.
3. `aStoredArchiveKeepsRunsInTheConfiguredBucket` in [factory-core/src/test/java/com/davidparry/factory/config/CloudConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/CloudConfigTest.java) is the first test of `CloudConfig`. It exercises the behavior named by that method: a stored archive keeps runs in the configured bucket. Other tests in that file: `aStoredSecretSourceReadsThroughTheBackendsReader`, `thePhraseScreenKeepsTheReadinessScopeOrAStandInAndEveryOtherNeedsIt`, `aLocalFactoryKeepsItsIntakeNoticesArchiveAndSecretsInThisProcess`.
