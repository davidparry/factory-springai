# CloudConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/CloudConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/CloudConfig.java).

## The type

The run's intake, notices, archive and secret source, the `PromptScreen` for text sent to the factory, and the `IntakePump` that turns each intake message into a board write and one pass of the run. With a `local` backend the intake and notices stay in this process, nothing is archived and secrets come from the process environment; any other backend's module supplies a `MessageQueue` and `MessageTopic`, an `ObjectStore` or a `SecretReader`, and the same wrapper here turns it into what the domain uses. An `IntakePoller` drains the queue here only when messages use a backend other than `local`; a local queue is drained by the application's intake endpoints when they are on. The screen looks only for instruction overrides from its fixed list unless the `screen` backend's module supplies a `ScreenModel`.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(CloudProperties.class)`.

Beans:

- `PromptScreen promptScreen(ObjectProvider<ScreenModel> models, ClasspathAgentPackLoader packs, ObjectProvider<ScreenListener> listeners)`: Screens the requirements and every answer a person gives before any agent reads them; a refusal escalates the run.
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
- `IntakePump intakePump(RunIntake intake, MemoryStore memory, RunDriver runs, GovernanceProperties governance)`
- `IntakePoller intakePoller(IntakePump pump, Sleeper sleeper)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "!local")`: Drains the intake queue on one daemon thread; a `local` intake has none here.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. CloudConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. CloudConfig uses `EnableConfigurationProperties` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. CloudConfig uses `JsonMapper` in this file.

## Training

1. What is `CloudConfig` responsible for?
2. Which beans does `CloudConfig` define?
3. What does the test `aStoredArchiveKeepsRunsInTheConfiguredBucket` cover?

### Answers

1. The run's intake, notices, archive and secret source, the `PromptScreen` for text sent to the factory, and the `IntakePump` that turns each intake message into a board write and one pass of the run.
2. `promptScreen`, `intakeCodec`, `noticeCodec`, `localIntake`, `queueIntake`, `localNotice`, `topicNotice`, `localArchive`, `objectArchive`, `localSecrets`, `storedSecrets`, `intakePump`, `intakePoller`.
3. `aStoredArchiveKeepsRunsInTheConfiguredBucket` in [factory-core/src/test/java/com/davidparry/factory/config/CloudConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/CloudConfigTest.java) is the first test of `CloudConfig`. It exercises the behavior named by that method: a stored archive keeps runs in the configured bucket. Other tests in that file: `aStoredSecretSourceReadsThroughTheBackendsReader`, `aCloudQueueCarriesTheIntakeAndACloudTopicTheNotices`, `aCloudIntakeIsDrainedByAPollerThatStartsStopped`, `withoutAScreenModelTheScreenLooksOnlyForPhrases`, `aScreenModelJudgesTextAgainstWhatTheReadinessPackAccepts`, `aScreenModelWithoutAReadinessScopeStopsStartup`.
