# Component catalog

What runs in this factory, split into library components and project code. A library component is a type this repository does not own. A project component is a type under `com.davidparry.factory`. Domain types import none of the libraries below; the domain's package-info files import only Spring Modulith's `@ApplicationModule`, which declares each package an application module. Embabel runs every run: the adapters implement its SPIs and DICE's, configuration wires them, and the meters listen to its events. Adapters are project code that call one library. Configuration only chooses beans. Each technology's adapters live in their own module under `backends/`, and the build packages only the modules it is asked for; the [README](../README.md) explains how to choose them.

```mermaid
flowchart LR
  domain[ProjectDomain]
  adapters[ProjectAdapters]
  embabel[EmbabelAgent]
  dice[DICE]
  springAi[SpringAI]
  aws[AwsSdk]
  gcp[FirestoreAndJdkHttp]
  azure[AzureCosmosSdk]
  boot[SpringBootJdbc]
  kafka[SpringKafka]
  redis[SpringDataRedis]
  mongodb[MongoDriver]
  vault[JacksonYamlAndFiles]
  modeljars[ModelJars]
  domain --> adapters
  adapters --> embabel
  adapters --> dice
  embabel --> springAi
  dice --> embabel
  adapters --> springAi
  adapters --> aws
  adapters --> gcp
  adapters --> azure
  adapters --> boot
  adapters --> kafka
  adapters --> redis
  adapters --> mongodb
  adapters --> vault
  adapters --> modeljars
```

## Library components

Versions are the ones [pom.xml](../pom.xml) builds with: Spring Boot 4.1.3, Embabel Agent 1.5.4, DICE 0.4.0, Spring AI 2.0.1, AWS SDK 2.31.50, Google Cloud Firestore 3.43.0, Azure Cosmos DB SDK 4.83.0, Spring Modulith 2.1.3, and ModelJars 0.1.81 with Integrallis models 0.5.23. Spring Boot manages the rest: Spring Framework 7.0.11, Spring for Apache Kafka 4.1.3 on kafka-clients 4.2.2, Spring Data Redis 4.1.3 on Lettuce 7.5.2, the MongoDB Java driver 5.8.1, Flyway 12.4.0, and Micrometer 1.17.3. Jackson is 3.1.8, the version Boot manages, its YAML module included, which runs on SnakeYAML Engine 3.0.1. The runtime also carries the Anthropic Java SDK 2.52.0, the OpenAI Java SDK 4.49.0, the MCP Java SDK 2.0.0, ONNX Runtime 1.22.0 with DJL's Hugging Face tokenizers 0.32.0, and the Kotlin standard library 2.3.21, which Embabel and DICE are written on.

### Embabel Agent 1.5.4

The agent platform. Each run is one of its processes. Project code implements its SPIs and calls its API; it does not reimplement them.

- **@Agent, @Action, @State, @AchievesGoal, @Provided**. An agent, its actions, the states it moves through, and the goals it reaches. FactoryPass and its Stage records are the factory's pass; ImprovementAgent is the improvement loop.
- **AgentPlatform, Agent, AgentProcess, ProcessOptions, Identities, IoBinding, InMemoryBlackboard**. Start a run as a process with its budget and owner, find it again by id, and resume it. Called by EmbabelRuns, HumanDesk, WaitSweeper, ScreenOverride, BoardTools, AgentImprovementWorkflow, and the configuration that wires them.
- **AgentProcessIdGenerator**. Names each process. WorkIdProcessIds makes a run's process id its work id.
- **Blackboard**. A run's objects: the requirements, verdicts, answers, design and stage. Called by EmbabelRuns, PassSteps, PassLimits, DesignChecks, FactoryContext, ContextPromotion, SpendGuardRail.
- **OperationContext, ActionContext, PromptRunner, Ai, LlmOptions, LlmInvocation, TemplateRenderer, PromptContributor, PromptContribution**. One model call from an action, with its options, tools, template and system prompt. AgentPack opens each step's runner on its role, and gives a step on the decision role an empty contribution in Embabel's current-date role, which leaves the date out of the judge's prompt. It renders a pack's system template with Embabel's TemplateRenderer and gives it to the runner as its system prompt. Called by PassSteps, AgentPack, StepModels, RoleStepModels, StepTools, StepMemory, LongTermStepMemory, FactoryTools, HumanRequests, FreshAi, ImprovementAgent.
- **RepeatUntilAcceptableBuilder and Feedback**. A loop that drafts, reviews, and stops at a draft the review accepts or at its limit. Called by ImprovementAgent, ImprovementSteps.
- **Budget, EarlyTerminationPolicy, EarlyTermination, Usage**. A run's budget, whose policies stop a process at its action, token or cost limit. PassLimits adds the kill switch and the run's deadline, and RunStates reads which one stopped a run. Called by EmbabelRuns, PassLimits, RunStates, FactoryMeters.
- **Awaitable, AbstractAwaitable, AwaitableResponse, AwaitableResponseException, ResponseImpact**. A process waiting for a person, and the answer that resumes it. QuestionsRequest and PersonRequest are the factory's two waits, and Stage throws one to wait. Called by QuestionsRequest, PersonRequest, Stage, RunStates.
- **AgentProcessRepository and AgentProcessStatusCode**. The processes the platform runs, and their status. When a process is not in this instance's memory, Embabel rebuilds it from its newest snapshot. Called by EmbabelRuns, HumanDesk, and the snapshot stores.
- **AgentProcessSnapshotStore, SerializedAgentProcessSnapshot, StoredSnapshotMetadata, AgentProcessPersistenceException**. The SPI that keeps each process's newest snapshot and writes it only at the version it expects. Implemented by InMemorySnapshots, RedisSnapshots, MongoSnapshots, DynamoSnapshots and CosmosSnapshots, and wrapped by CheckedSnapshots. On jdbc, Embabel's own JdbcAgentProcessSnapshotStore keeps them, wired by JdbcMemoryAutoConfiguration.
- **ContextRepository and Context**. The SPI for named contexts that outlive one run. Implemented by InMemoryContexts, RedisContexts, MongoContexts, DynamoContexts, CosmosContexts and JdbcContexts, and wrapped by CheckedContexts. FactoryContext, ContextUpdates, HumanLinks and the admin endpoints read them.
- **Tool, DelegatingTool, ToolCallContext, @LlmTool, ToolControlFlowSignal**. A tool a model may call, a wrapper around one, and the values a call carries outside the prompt. BoardTools declares the board's tools, CountedTool caps a tool's calls, and GuardedMcpTool holds an MCP tool to the allowlist. Called by FactoryTools, RunConfig, PassSteps, StepFailedException, EmbabelRuns, FactoryMcpMeta.
- **ToolCallContextMcpMetaConverter and SpringToolCallbackWrapper**. Copy chosen tool-call values into an MCP call's `_meta`, and turn Spring AI's MCP tool callbacks into Embabel tools. Called by FactoryMcpMeta, RunConfig.
- **UserInputGuardRail, TokenBudgetGuardRail, GuardRailViolationException, ValidationResult**. Check a call before it is sent. SpendGuardRail refuses a call once every model its role may use is over budget, RoleStepModels adds the token guardrail, and StepFailures reads a refusal.
- **AgenticEventListener and the process events**. AgentProcessWaitingEvent, AgentProcessCompletedEvent, AgentProcessFailedEvent, ObjectAddedEvent, ActionExecutionStartEvent, LlmInvocationEvent, LlmResponseEvent, LlmCallFailedEvent and the rest. Called by PassEvents, BoardEventPublisher, FactoryMeters, ModelEvents, ReplayRecorder.
- **LlmService, SpringAiLlmService, PricingModel, OptionsConverter, TokenCountEstimator, Thinking**. A model Embabel can call, its price, and how its options reach it. Called by ProviderModels, AnthropicModels, OpenAiModels, OllamaModels, ModelJarsModels, ModelServices, ModelPrices, JTokkitTokenEstimator, LlmConfig.
- **AnthropicModelFactory, AnthropicCachingConfig, OpenAiCompatibleModelFactory, OpenAiReasoningEffort**. Embabel's Claude and OpenAI services, with Claude's prompt cache and OpenAI's reasoning effort. Called by AnthropicModels, OpenAiModels, LlmConfig.
- **ProviderInitialization and RegisteredModel**. How a provider registers its models with Embabel at startup. LlmConfig builds every configured model and registers each under its name, so Embabel's model provider lists them all.
- **RoleResolver, RoleResolution, ModelSelectionContext, ModelSelectionCriteria**. Pick the model for a role. FactoryRoleResolver picks a step's model from its role and moves on to the next one when a model is cooling down or over budget.
- **DecisionService, DecisionSpec, ChoiceQuestionSpec, Question, DecisionRequest, DecisionResponse, ClassificationResult, DecisionServiceRegistry**. Ask a set of multiple-choice questions about a text. The input screen's questions go through them: InputScreen and ScreenQuestions ask, PhraseDecisions and ModelJarsDecisions answer, and ScreenOverride lets a named reviewer overrule a refusal.
- **EmbeddingService and ModelProvider**. The embedding model long-term memory searches with. Called by LongTermEmbeddings, FreshAi, StoredPropositionRepository and each proposition store.
- **InvalidLlmReturnFormatException, InvalidLlmReturnTypeException, EmptyLlmResponseException, MaxIterationsExceededException, ActionException**. What a failed call throws. StepFailures gives each a reason code.
- **The ONNX starter**. Runs all-MiniLM-L6-v2 inside the JVM as the default embedding model. It downloads the model from Hugging Face into `~/.embabel/models` on the first start, and the application does not start when that download fails.
- **The observability starter**. Observes each process, action, model call and tool loop through Micrometer, adds Embabel's own meters, and carries the process id in the logging context.
- **User**. The person a process runs for. Called by RunOwner.

### DICE 0.4.0

Embabel's memory library. Long-term memory is DICE's propositions.

- **Proposition, PropositionStatus, EntityMention, MentionRole**. One thing long-term memory holds, with its confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a run, MemoryViews shows them, PropositionCodec writes them as JSON, and ObsidianNotes writes them as notes.
- **PropositionRepository, PropositionQuery, PropositionStoreType, InMemoryPropositionRepository**. The SPI long-term memory is kept behind. StoredPropositionRepository implements it once over each backend's store: JdbcPropositions, RedisPropositions, MongoPropositions, DynamoPropositions, CosmosPropositions and ObsidianPropositions. The memory backend is DICE's own in-memory repository.
- **SimilarityResult, TextSimilaritySearchRequest, RetrievableIdentifier**. Search by meaning, the last from Embabel's RAG module. Called by StoredPropositionRepository.
- **PropositionReviser, LlmPropositionReviser, RevisionResult**. Weigh a new proposition against those it may repeat, refine or contradict, on the decision role's model. Called by LongTermLearning, LongTermConfig.
- **DreamLoopOrchestrator, DefaultDreamLoopOrchestrator, CollectorRunner, DecayCollectorStrategy, AbstractionPass, ContradictionResolutionPass, DecaySweepPass, LlmPropositionAbstractor**. The dream loop: once enough has changed in a context, it lets propositions fade, settles contradictions, and abstracts many propositions into fewer. Called by DreamLoop, LongTermConfig.
- **Memory**. DICE's memory tool, which a step's model may call to search a context. Called by LongTermStepMemory.

### Spring AI 2.0.1

Embabel calls models through Spring AI, so most of Spring AI runs inside Embabel. Project code imports only these types:

- **OllamaChatModel, OllamaApi, OllamaChatOptions, ToolCallingManager, ChatOptions**. A local Ollama model, served to Embabel as a SpringAiLlmService. Called by OllamaModels, LlmConfig.
- **ChatModel, ChatResponse, Generation, Prompt, DefaultToolCallingChatOptions, ToolCallback**. The chat model the ModelJars module serves its in-JVM models as, with the window, seed and think switch it adds to Spring AI's options. Called by ModelJarsChatModel, ModelJarsChatOptions, ModelJarsModels.
- **AnthropicCacheTtl**. Claude's prompt-cache lifetime. Called by AnthropicModels.
- **SyncMcpToolCallbackProvider**. The MCP client's tools, as Spring AI tool callbacks. Called by RunConfig.
- **JTokkitTokenCountEstimator**. A local token count on the o200k_base encoding. Called by JTokkitTokenEstimator.
- **NonTransientAiException and TransientAiException**. Spring AI's retry classification. Called by StepFailures.
- **ChatMemoryAutoConfiguration**. Spring AI's in-chat memory. FactoryApplication excludes it, because a run keeps its history on its blackboard.

### Spring Boot

- **Spring Boot 4.1.3**. Starts the process, serves HTTP, and binds `application.yml`. Called by FactoryApplication, the `@Configuration` classes AdminConfig, BackendConfig, CloudConfig, HitlApiConfig, HitlConfig, ImprovementConfig, LlmConfig, LongTermConfig, MemoryConfig, ObservabilityConfig, PrometheusReadConfig and RunConfig, and the `@ConfigurationProperties` types CloudProperties, ContextProperties, GovernanceProperties, HitlProperties, ImprovementProperties, LongTermProperties, MemoryProperties, ModelsProperties and RunProperties, and each module's own: AwsProperties, CosmosMemoryProperties, DynamoMemoryProperties, GcpProperties, KafkaBackendProperties, ModelJarsProperties, ModelJarsScreenProperties, ObsidianBackendProperties, RedisBackendProperties.
- **Auto-configuration**. Each technology module lists its `@AutoConfiguration` in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`: AwsAutoConfiguration, DynamoMemoryAutoConfiguration, GcpAutoConfiguration, CosmosMemoryAutoConfiguration, JdbcMemoryAutoConfiguration, KafkaMessagingAutoConfiguration, MongoMemoryAutoConfiguration, ObsidianMemoryAutoConfiguration, RedisMemoryAutoConfiguration, ModelJarsAutoConfiguration, ModelJarsScreenAutoConfiguration. The modules build on the clients Boot configures: the DataSource and Flyway from `spring.datasource.*`, Kafka from `spring.kafka.*`, Lettuce from `spring.data.redis.*`, and the MongoDB client from `spring.mongodb.*`. The obsidian module needs no client: it writes files. Embabel's starters are auto-configuration too: the agent platform, its observability, the ONNX embedding model, and in the jdbc module the JDBC starter.
- **`AutoConfigurationImportFilter`**. BackendAutoConfigurationFilter leaves out the auto-configuration a module's technology brings, such as the DataSource and Flyway for jdbc, unless some component uses one of that module's backends.
- **`SpringBootCondition`**. OnBackendCondition, behind `@ConditionalOnBackend`, builds a bean only when a component uses one of the named backends. CloudConfig, ImprovementConfig, LlmConfig, LongTermConfig, MemoryConfig, and every module's auto-configuration but ModelJarsAutoConfiguration choose their beans with it. That one builds the modeljars provider's models whenever the module is packaged, because no backend setting names a model provider.
- **`FailureAnalyzer`**. BackendNotPackagedFailureAnalyzer turns BackendNotPackagedException into a startup failure that names the setting and the Maven flag that packages its module.
- **Actuator info**. BackendInfoContributor adds the packaged modules and each component's backend to `/actuator/info` under `factory`.
- **The binder**. AgentPacks binds each pack's front matter with Boot's binder through YamlBinding, so its keys are relaxed as `application.yml`'s are, and a key nothing reads is refused.
- **`ApplicationReadyEvent`**. Once the application is ready, RedisPersistenceCheck asks Redis whether append-only persistence is on, and ObsidianVaultCheck counts the vault's notes and checks that the folder can be written.

### Spring Framework 7.0.11

- **`@Configuration`, `@Bean`, `@Primary`**. The config package and each module's auto-configuration. A module's context repository is `@Primary`, because Embabel declares an in-memory one of its own.
- **JdbcClient and TransactionTemplate**. JdbcContexts, JdbcPropositions, JdbcSnapshotIndex, JdbcImprovementStore, JdbcMemoryAutoConfiguration.
- **`@Conditional`**. ConditionalOnBackend is composed on OnBackendCondition.
- **`BeanFactoryPostProcessor`**. BackendCheck stops startup before any bean is built when a setting names a backend no packaged module provides.
- **`Ordered`**. FactoryRoleResolver goes ahead of Embabel's own role resolver, and HitlApiConfig and BackendCheck order themselves.
- **`SmartLifecycle`**. IntakePoller starts and stops the intake thread with the context, ImprovementWorker its worker, and HitlConfig the wait sweeper.
- **`ResourcePatternResolver` and `Resource`**. AgentPacks reads `classpath*:agents/*/agent.md` and each pack's `prompts/<id>.jinja`, and its `prompts/<id>.system.jinja` when it has one.
- **`ApplicationListener`**. RedisPersistenceCheck and ObsidianVaultCheck.
- **RestClient and JavaMailSender**. LlmConfig builds the Ollama client on the RestClient builder Boot configures from `spring.http.clients` (`spring-boot-starter-restclient`), which gives it its connect and read timeouts. Embabel's Anthropic client takes the builder too but sends through OkHttp. EmailInbox sends a person's request by mail.
- **RetryTemplate and RetryPolicy**. OllamaModels gives Ollama's chat model a template that sends each request once, so the step's retry, Embabel's, is the only one.

### Spring Modulith 2.1.3

The release line for Spring Boot 4.1. Only its annotations jar, `spring-modulith-api`, is on the runtime classpath. The model, `spring-modulith-core`, is test-only and runs on ArchUnit.

- **`@ApplicationModule`**. Declares a domain package an application module, with its id, its display name and the modules it may depend on. The package-info of agent, design, improvement, memory, readiness and run carry it.
- **ApplicationModules**. The model of those modules, built from the compiled classes. DomainModulesTest verifies it and draws [domain-modules.md](domain-modules.md) from it. ArchitectureTest and ModuleArchitecture read from it which types each module exposes.

### Micrometer and Prometheus

- **MeterRegistry, Counter, Timer, MeterFilter**. AppMeters names the meters. FactoryMeters records them from Embabel's events, MeteredNoticeListener counts notices, BoardEventPublisher, KafkaBoardEvents and ReplayRecorder count what they send and record, and MetricTagGuard keeps unbounded tags off them. Embabel's observability starter adds observations of each process, action and model call. The Prometheus registry is the `micrometer-registry-prometheus` dependency. The laptop's Cloud Foundry stack runs Prometheus 3.15.1, keeps every scraped sample for 15 days, and the admin UI's Prometheus tab reads that store.

### Jackson

- **JsonMapper**. Reads and writes the factory's JSON: snapshot fields, contexts, board events, intake messages, status notices, propositions, the vault's access times, and answers checked against a JSON schema. Called by SnapshotFields, ContextCodec, PropositionCodec, BoardEventCodec, IntakeCodec, NoticeCodec, PassEvents, PassSteps, BoardTools, AnswerReader, JsonSchemas, HumanBlock, MemoryViews, ObsidianPropositions, ReplayRecorder, and the config classes that build the mapper.
- **KotlinModule**. Lets Jackson build DICE's Kotlin classes, such as Proposition. Called by PropositionCodec.
- **YAMLMapper**. Writes and reads the YAML properties at the top of each Obsidian note, the front matter Obsidian shows in its Properties panel. Lines are never split, so each property stays on one line, and a hand-edited value is read leniently: a number in quotes, `true` in quotes, a date without a time. Called by ObsidianNotes.
- **Jackson's annotations**. `com.fasterxml.jackson.annotation`, which Jackson 2 and 3 share. Stage names its type with them, so a snapshot restores the stage it saved, QuestionsRequest and PersonRequest name their creators, and NoticeCodec leaves null fields out.
- **Jackson 2 ObjectMapper**. The Cosmos DB SDK's own JSON library, under `com.fasterxml.jackson`. CosmosMemoryContainers uses it to size a document the way Cosmos DB will before it is sent.

### AWS SDK 2.31.50

- **SqsClient**. One queue. Called by SqsMessageQueue.
- **SnsClient**. One topic. Called by SnsMessageTopic.
- **DynamoDbClient**. The `factory-spend` table, and the memory tables when a memory part uses dynamodb. A snapshot or a context is a head item holding its version and its body in chunks of at most 300 KB, and TransactWriteItems writes the head and the chunks only while the head is still at the version expected; a document over 100 writes or 4 MB is refused before anything is sent. Called by DynamoSpendStore, DynamoSnapshots, DynamoContexts, DynamoPropositions, DynamoMemoryTables, DynamoItems.
- **S3Client**. One bucket, by DNS name on AWS and path-style on an emulator. A write that finds no bucket creates it in the configured region. Called by S3ObjectStore.
- **SecretsManagerClient**. One named secret. Called by AwsSecretReader.
- **AwsClientBuilder, Region, StaticCredentialsProvider, ProfileFile**. Shared client setup in AwsEndpoint. Without an endpoint the SDK uses the region's own, and without keys its default credential chain; the `sts` module lets that chain assume a role from a web identity token, as on EKS. With keys, an empty profile is supplied so a machine-local `use_fips_endpoint` value cannot stop the emulator clients from building.

### Google Cloud Firestore 3.43.0

- **Firestore, FirestoreOptions, InstantiatingGrpcChannelProvider, FixedCredentialsProvider**. Firestore's own TLS host with Application Default Credentials, or a plaintext channel with emulator credentials when `factory.gcp.endpoint` is set. Called only by FirestoreSpendStore.
- **GoogleCredentials** (Google Auth Library 1.48.0). Application Default Credentials for the GCP adapters on Google: GcpHttp adds their bearer token to each REST call, and FirestoreSpendStore hands them to the Firestore client. Looked up only when a component calls Google, never for an emulator. Called by GcpAutoConfiguration and GcpHttp.

### Azure Cosmos DB SDK 4.83.0

- **CosmosClient, CosmosDatabase, CosmosContainer**. One gateway-mode client and the memory containers, opened by CosmosMemoryContainers. CosmosAccount reads the endpoint and key from `AZURE_COSMOS_ENDPOINT` and `AZURE_COSMOS_KEY`, never from YAML.
- **CosmosItemRequestOptions**. A snapshot, a context and a proposition are each one document, partitioned by its own id. A snapshot or a context is replaced only with the ETag it was read with, so a writer that lost a race is refused, and a document over 2 MB is refused before it is sent. Called by CosmosMemoryContainers.
- **SqlQuerySpec and SqlParameter**. Parameterized queries, such as a context's propositions or a parent's snapshots. Called by CosmosMemoryContainers, CosmosSnapshots, CosmosPropositions.

### Spring for Apache Kafka 4.1.3

- **KafkaTemplate, ProducerFactory, DefaultKafkaProducerFactory**. KafkaSender sends text records and waits a bounded time for the broker to take each one. KafkaBoardEvents sends one board event for each object a run adds to its blackboard; one that fails to send is logged and counted, and the run goes on. Called by KafkaSender, KafkaBoardEvents, KafkaMessagingAutoConfiguration.
- **ConsumerFactory and the kafka-clients Consumer**. KafkaMessageQueue reads run intake in one consumer group and commits what it hands out before it returns it, so each record is handed out at most once. Called by KafkaMessageQueue, KafkaMessagingAutoConfiguration.
- **TopicBuilder and NewTopic**. The intake, notice and board-event topics. Called by KafkaMessagingAutoConfiguration.

### Spring Data Redis 4.1.3

- **StringRedisTemplate and RedisScript**. The snapshots, contexts, propositions and token spend on Lettuce. A snapshot or a factory context is saved by one Lua script that checks the stored version first, so the check and the write are one atomic step, and they run the same on Redis 7.0, Redis 8 and Valkey. Called by RedisSnapshots, RedisContexts, RedisPropositions, RedisSpendStore, RedisPersistenceCheck, RedisMemoryAutoConfiguration.
- **Persistence**. Memory kept in Redis needs append-only persistence. RedisPersistenceCheck logs a warning at startup when Redis reports it off.
- **Redis or Valkey**. The module runs on Redis 8 and on Valkey 9.2, the BSD-licensed fork, with the same `redis` backend and settings. CI runs its tests on both.

### MongoDB Java driver 5.8.1

- **MongoDatabase and MongoCollection**. Boot connects from `spring.mongodb.*`; MongoMemoryCollections opens the collections and indexes the snapshots by parent and status and the propositions by context. Every write is to one document, so none needs a transaction or a replica set. Called by MongoMemoryCollections, MongoSnapshots, MongoContexts, MongoPropositions.
- **Filters, Updates, Sorts, Projections, Indexes, FindOneAndUpdateOptions, ReplaceOptions**. Query, update and index builders. A snapshot or a factory context is replaced only while its stored version is still the one expected. Called by the MongoDB adapters.

### ModelJars 0.1.81 and Integrallis models 0.5.23

- **ModelJarRegistry, ModelJarDescriptor, ModelRagQualificationRegistry, ModelToolQualificationRegistry, QualifiedChatTemplates**. The marker JARs on the classpath. Each names a GGUF model by a Maven coordinate, pins the SHA-256 of its weights, gives its context window and records the chat templates ModelJars qualified it with. Reading them loads no weights. Called by ModelJarsCatalog; ModelJarsModels reads the descriptors it returns.
- **ModelJars, ModelJar, ModelJarRuntime, ModelLoadOptions**. Open one model with one window. The first open downloads the weights into `~/.modeljars/cache` and checks them against the marker's SHA-256. Called by ModelJarsChatModel, ModelJarsDecisions.
- **ModelJarDecisionRuntime, Choice, AnswerSpace, Verdict**. A model opened to answer multiple-choice questions instead of writing text. Each Choice is a question with its labels and what each label covers; the runtime reads the text once and answers every question from the logits of the next token, as a Verdict holding each label's probability. ModelJarsDecisions serves it to Embabel as a DecisionService.
- **ModelJarException**. What ModelJars throws. ModelJarsFailures reads it as a missing model, as weights that could not be downloaded or verified, or as a model this JVM cannot run.
- **ModelsSpringAiChatModel, TextGenerationModel, ChatTemplate, SamplingOptions**. The Integrallis engine, which runs a GGUF model on the CPU through the JDK's Vector API and serves it as a Spring AI ChatModel, with its chat template and sampler. ModelJarsModels serves that to Embabel as a SpringAiLlmService. The JVM needs `--add-modules=jdk.incubator.vector` and `--enable-native-access=ALL-UNNAMED`. Called by ModelJarsChatModel, ModelJarsCatalog, ChatTemplates.

### JDK

- **java.net.http**. GcpHttp's HttpClient carries every GCP REST call, so PubSubMessageQueue, PubSubMessageTopic, GcsObjectStore, and GcpSecretReader import no Google REST client. HttpSend carries the inboxes' calls, PrometheusClient the admin UI's queries, and HttpGitHubClient the improvement loop's pull requests. StepFailures reads an HttpTimeoutException as a timeout.
- **java.sql**. The JDBC adapters, through Spring's JdbcClient.
- **java.nio.file and FileChannel**. The Obsidian vault. ObsidianVault writes each note to a temporary file and moves it into place in one step, so Obsidian and the factory never read half a note. It holds a FileChannel lock on `.factory/lock` while it writes, so processes on one host take turns.

### Flyway and PostgreSQL

- **Flyway**. Applies the jdbc module's `db/migration` when any component uses jdbc. BackendAutoConfigurationFilter leaves Flyway and the DataSource out otherwise.
- **PostgreSQL JDBC driver**. The snapshots, contexts, propositions and improvement records when a component uses jdbc.

### Logging and traces

- **SLF4J**. Loggers in adapters. The domain does not log.
- **OpenTelemetry**. On the classpath through Embabel's observability starter, as Micrometer Tracing's OpenTelemetry bridge. Application meters go through Micrometer.

### Packs and people's decisions

- **SnakeYAML**. Splits an agent pack's front matter from its body. Called by FrontMatter.
- **commonmark-java**. Renders a pack's Markdown page for a person's decision as HTML, once, when the pack loads. Called by MarkdownPage.
- **JSON Schema Validator**. Checks a person's answer against its form's schema, and a step's output against a rule's `when.output` schema. Called by AnswerReader, JsonSchemas, SchemaOutputCheck.
- **Jakarta Mail**. The message an email inbox sends, through Spring's JavaMailSender. Called by EmailInbox.

### Test-only libraries

These are not on the runtime classpath.

- **JUnit Jupiter 6 and AssertJ**. Unit tests, and the contract suites.
- **Cucumber**. `factory-app/src/test/resources/features`.
- **Testcontainers 2.0.5**. PostgreSQL, Kafka, MongoDB as a one-member replica set, Redis or Valkey, and the Floci emulators.
- **Floci 2.17.0**. The AWS, GCP and Azure emulators. The aws, gcp and azure modules' integration tests, such as `FlociAwsSmokeIT`, `FlociGcpSmokeIT` and `CosmosSnapshotsIT`, and `BackendBootIT` and `FactoryStackE2EIT` in factory-app talk to them. No production type imports Floci.
- **factory-test-contracts**. The suites every backend's integration tests extend, so each technology passes the same behavior: SnapshotStoreContract, ContextRepositoryContract, PropositionRepositoryContract, ImprovementStoreContract, MessageQueueContract, MessageTopicContract, SpendStoreContract, ObjectStoreContract, SecretReaderContract, and BoardEventsContract, plus UnreachableBackendContract for a memory backend whose server is down, where a backend that keeps only some memory parts leaves the others out. ModuleArchitecture holds the ArchUnit rules every module runs over its own classes, and TestCodeArchitecture the rules every module runs over its own tests. ContractNames gives each test fresh names so tests sharing an emulator never read each other's data, TestImages pins every container image, TrustedCertificates adds an emulator's self-signed certificate to the JVM's trust store, and WordEmbeddings is an embedding model that counts words, so the proposition suites search by meaning without a model.
- **ArchUnit**. ArchitectureTest keeps the cloud, Kafka, Redis, MongoDB, and Cosmos DB SDKs, the YAML libraries, Spring Boot, Spring AI and Embabel out of the domain, keeps Embabel to the adapters, the configuration and the meters, and keeps the provider SDKs to the model layer, where only StepFailures and LlmConfig outside it may name them. It also makes every domain package declare its module, keeps Spring Modulith to the package-info files, and holds code outside the domain to the types each module exposes. ModuleArchitecture keeps a module from declaring domain classes, depending on another technology module, reading the clock other than through the injected Clock, or using a type a domain module does not expose. It also makes every auto-configuration wait for its backend, refuses a component or bean outside an auto-configuration, and makes a bean that returns one of core's types name the component it serves; a model provider's models are exempt from the first and the last. TestCodeArchitecture lets only TestImages name a container image and keeps every Redis container on `-Dredis.server`. The Obsidian module lets only ObsidianVault change files and only ObsidianNotes use YAML, and keeps ObsidianNotes away from files and logs. The ModelJars module lets only ModelJarsChatModel and ModelJarsDecisions open a model, and only ModelJarsCatalog read the markers.

## Project code

Each line is one type in this repository. **Library** is what that type imports. `none` means the type stays on project types and the JDK, with no Embabel, DICE, Spring, Jackson, AWS, Google, Azure, Kafka, Redis, or MongoDB import. Each section names its package and the module that holds it.

### Application

`com.davidparry.factory` in `factory-app`

- **FactoryApplication**. The Spring Boot entry point: `main` starts the factory from the configuration classes found under `com.davidparry.factory` and the auto-configuration of each packaged backend module. Library: Spring Boot.

### Domain

`com.davidparry.factory.domain` in `factory-core`

- **package-info**. Cloud-neutral core: the agents' ids, roles and try limits and the rules that hold a run for a person, a run's ports and records, the design outputs and their checks, the readiness verdict and its post-check, the ids memory is kept under, and the improvement workflow's store and judgments. Library: none.

### Domain: agents

`com.davidparry.factory.domain.agent` in `factory-core`

- **AgentId**. Stable name of one task-specific agent. Library: none.
- **AskCondition**. When a rule in a pack's `human` block asks a person. Library: none.
- **AskKind**. Which side of a step a rule asks on: a review of a successful try, or a decision on a failure that would otherwise retry or end the run. Library: none.
- **AskRule**. One rule of a pack's `human` block: when it asks a person, what the request shows and accepts, and who hears about it. Library: none.
- **HumanOutcome**. What a person decided on a request: let the output stand, run the step again with fresh counts, run it again with their note, or end the run. Library: none.
- **HumanPage**. What a request shows and accepts: the page, the outcomes it offers, the JSON Schema an answer must match, and the form hints for the page's fields. Library: none.
- **HumanRulebook**. The `human` rules of every pack, by agent. Library: none.
- **HumanRules**. A pack's `human` block: the rules that ask a person, in the order they are checked, who hears about a request, how long it stays open, and how often a person may send one step back. Library: none.
- **ModelRole**. How an agent is allowed to use a model, which decides temperature and which configured model it gets. Library: none.
- **OutputCheck**. Whether a step's output, as the JSON stored with its attempt, matches an `output` rule. Library: none.
- **PageValues**. What a request page's placeholders read: `{{work}}`, `{{agent}}`, `{{step}}`, `{{reason}}`, `{{tries}}`, and `{{output}}` or a JSON Pointer into it. Library: none.
- **ReasonCode**. Every fixed code that says why a step failed, a limit stopped a run or a guardrail, such as the input screen, fired. Library: none.
- **Sleeper**. Waits between a step's retries and between polls of the intake queue. Library: none.
- **StepAttempt**. One try at a step, kept on the run's blackboard: what came back, or why it failed. Library: none.
- **StepFailure**. Why one attempt at a step failed, classified by what a retry can do about it. Library: none.
- **StepKey**. Names one step of a run, such as `readiness#2` for the second readiness round. Library: none.
- **TryLimit**. A step's own try limit, from a pack's `tries` rule: the step pauses for a person on the `tries`-th failure of `kinds` since its last success or decision. Library: none.
- **package-info**. What the factory's agents are and what a person's rules ask of them: agent ids and steps, the record of each try, the reasons a try fails, and the rules that hold a run for a person's review or decision. Library: Spring Modulith.

### Domain: runs

`com.davidparry.factory.domain.run` in `factory-core`

- **HumanDecision**. What a person decided on a request, added to the run's blackboard by their answer, so the admin API shows `Producer.human()` as who put it there. Library: none.
- **HumanDelivery**. How one notice reached, or failed to reach, one inbox, added to the link's index context rather than the run's blackboard so a slow send never conflicts with a running pass. Library: none.
- **HumanLink**. A link issued for a request, kept on the run's blackboard beside the `HumanRequest`. Library: none.
- **HumanNotice**. The fixed facts a notice about a request carries: what is needed, where, the rule that fired, the expiry and, when it opened, the link. Library: none.
- **HumanNotifier**. Tells people about a request through the inboxes its rule names. Library: none.
- **HumanRequest**. What the run asked a person, kept on its blackboard and copied from the rule that fired, so editing the pack does not change an open request. Library: none.
- **HumanRequestStatus**. Where a request stands, worked out from the run's blackboard each time rather than stored: answered, expired, closed because the run is final or has moved past it, or open. Library: none.
- **IntakeMessage**. A start or a clarification answer delivered to one work. Library: none.
- **IntakePump**. Turns an intake message into a start or an answer of the work's run. Library: none.
- **KillSwitch**. Stops passes in this process. Library: none.
- **LinkTarget**. The first object in a link's index context: which work and request the link answers. Library: none.
- **RequestTokens**. Issues the ids and link tokens of a person's requests, and hashes a token the way the link index stores it. Library: none.
- **RiskTier**. How much care a run's work calls for. Library: none.
- **RunArchive**. Stores what a completed run's blackboard held for one work as one object. Library: none.
- **RunGovernance**. Who is accountable for a run, and the `RiskTier` it was started at. Library: none.
- **RunIntake**. Accepts a start or a clarification answer for a work. Library: none.
- **RunNotice**. Publishes a run's status when it waits for answers, completes or escalates. Library: none.
- **RunRequest**. Starts or resumes the run for a work. Library: none.
- **RunResult**. Where a run stopped this time: finished, or waiting for answers. Library: none.
- **RunState**. Where a run stands, read from its process each time it is asked for. Library: none.
- **RunStatus**. Where a run stands, after Embabel's `AgentProcessStatusCode`: its STUCK is `ESCALATED` here, because a person has to step in. Library: none.
- **Runs**. Starts, answers and reads the run of each work. Library: none.
- **ScreenDecision**. One decision the prompt screen made about a text, kept so a replay can show the questions, the scores and whether the verdict was reused from the screen's memory. Library: none.
- **ScreenListener**. Hears each decision the prompt screen makes. Library: none.
- **SecretSource**. Resolves a named secret to its value. Library: none.
- **StatusNotice**. The status change a `RunNotice` publishes when a run waits for answers, completes or escalates. Library: none.
- **UnownedStart**. A start named no owner, and the deployment named none either. Library: none.
- **package-info**. A work's run, from intake to completion, as the factory's ports see it. Library: Spring Modulith.

### Domain: design

`com.davidparry.factory.domain.design` in `factory-core`

- **ApplicationSurvey**. What a run's application tree already declares, read from its build manifests before a model writes a technical design. Library: none.
- **CitesRequirements**. A component draft every component of which cites a requirement id the run's requirements hold, as `DesignGuard` decides. Library: Jakarta Validation.
- **ComponentDraft**. Structured output of the design-components agent: each component names the requirement ids it covers. Library: none.
- **CoversDraft**. A traceability report that covers exactly the requirement ids the run's component draft cites, as `TraceabilityGuard` decides. Library: Jakarta Validation.
- **DesignGuard**. What makes a component draft usable: at least one component, and every component citing at least one requirement id that appears in the requirements text. Library: none.
- **FitsApplication**. A technical design that copies the run's application survey and cites only requirement ids the component draft cites, as `TechnicalDesignGuard` decides. Library: Jakarta Validation.
- **RiskList**. Structured output of the design-risks agent: the risks the requirements imply, one string each. Library: none.
- **TaskPlan**. Structured output of the design-task-plan agent: the tasks the requirements call for, each citing one requirement id. Library: none.
- **TaskPlanGuard**. What makes a task plan traceable: every task cites a requirement id the component draft cites. Library: none.
- **TechnicalDesign**. Structured output of the design-technical agent: what the surveyed application is, the changes the task plan calls for on that stack, a Given/When/Then scenario for each change, and the choices the survey does not settle. Library: none.
- **TechnicalDesignDocument**. The technical design written down so it can be read beside the requirements. Library: none.
- **TechnicalDesignGuard**. What makes a technical design usable: it copies the application survey, every change cites a requirement id the component draft cites and has a Given/When/Then scenario for that id, and an open choice is not one the survey already settled. Library: none.
- **TraceabilityGuard**. What makes a traceability report true: it covers exactly the requirement ids the component draft cites, and every task of the plan cites one of them. Library: none.
- **TraceabilityReport**. Structured output of the traceability agent: the requirement ids the draft covers. Library: none.
- **TracesToDraft**. A task plan every task of which cites a requirement id the run's component draft cites, as `TaskPlanGuard` decides. Library: Jakarta Validation.
- **package-info**. The design steps' structured outputs and the checks they must pass: the component draft, the risks, the task plan, the traceability report and the technical design. Library: Spring Modulith.

### Domain: readiness

`com.davidparry.factory.domain.readiness` in `factory-core`

- **GoldenCase**. One saved readiness case: requirements text with the status a verdict on it must have and the acceptance criteria it must cite. Library: none.
- **ReadinessGuard**. Rules the judge cannot override from the prompt: READY without a cited acceptance criterion is downgraded to NEEDS_CLARIFICATION. Library: none.
- **ReadinessStatus**. The readiness judge's call on a requirements document. Library: none.
- **ReadinessVerdict**. Structured output of the readiness agent: its call on the requirements, how confident it is, what is missing, the acceptance criteria it cites, and why. Library: none.
- **RequirementsDocument**. The requirements text a run works from: `EmbabelRuns` binds it to the run's process as the run starts, and the screen, readiness and design steps read it from the blackboard. Library: none.
- **package-info**. Whether the requirements are ready to design from. Library: Spring Modulith.

### Domain: work and context ids

`com.davidparry.factory.domain.memory` in `factory-core`

- **ContextId**. Names memory that outlives a single work's board, such as everything learned about one product, after Embabel's `ContextId`. Library: none.
- **Producer**. Who put an object on a run's blackboard: an agent, a named source such as the memory context an answer was copied from, or a human. Library: none.
- **WorkId**. Identifies one piece of work whose memories an agent may read and write. Library: none.
- **package-info**. The names the factory's memory is read by: the `WorkId` a run's process is keyed by, the `ContextId` of a memory context that outlives runs, and who put an object on a run's blackboard. Library: Spring Modulith.

### Domain: improvement

`com.davidparry.factory.domain.improvement` in `factory-core`

- **ChangeKind**. What a judgment asks for next: a pack change, a code change, a configuration change, instructions a person follows, or no change. Library: none.
- **FileEdit**. One file a judgment proposes to write. Library: none.
- **ImprovementStore**. The replay of every pass and the judgments of the agents that took part. Library: none.
- **ImprovementWorkflow**. The improvement workflow for one stopped pass: triage, draft, and review. Library: none.
- **Judgment**. How one agent did on one pass, and what should change. Library: none.
- **LeasedPass**. A pending pass a worker has leased. Library: none.
- **PassView**. One recorded pass, as the admin API lists it. Library: none.
- **PublishResult**. What happened when a judgment was offered to GitHub. Library: none.
- **ReplayTurn**. One row of a pass's replay, in the order it happened. Library: none.
- **TurnDraft**. One replay row before the store numbers it. Library: none.
- **TurnKind**. What one row of a pass's replay is: a model turn, a tool body, a screen decision, the context that was cut, the pack that was in force, the pass's metrics, or a judgment. Library: none.
- **Verdict**. How an agent did against the pack that was in force for the pass. Library: none.
- **package-info**. A finished pass's replay and the judgment the improvement workflow makes of it. Library: Spring Modulith.

### Adapter: the factory pass on Embabel

`com.davidparry.factory.adapter.pass` in `factory-core`

- **AgentPack**. What one `agents/<pack>/agent.md` says of its agent beyond the prompt, which is the Jinja template `prompts/<id>.jinja` and, when the pack has one, the system template `prompts/<id>.system.jinja`: the model category it runs on, the text it reads for the input screen, its tools, what it reads from long-term memory and the rules that hold a run for a person. Library: Embabel Agent.
- **AgentPacks**. Every agent pack on the classpath, each `agents/<pack>/agent.md` with a prompt template at `prompts/<id>.jinja`, and a system template at `prompts/<id>.system.jinja` when it has one. Library: Spring Framework.
- **ApplicationSources**. Reads the application a run points at, without writing to it and without a credential. Library: JDK XML.
- **ContextPromotion**. Copies the answers a person gave a run into each memory context the run read, once the run completes, so the next run on that context starts with them. Library: Embabel Agent.
- **DesignChecks**. The validators of the design outputs' constraints, which check an output against what the run holds: the requirements, the component draft and the task plan on the blackboard of the process the output was made for. Library: Jakarta Validation, Embabel Agent.
- **DesignDocuments**. Writes a technical design document into the surveyed application's `design` directory. Library: none.
- **EmbabelRuns**. Runs the factory's pass as Embabel processes named after their work. Library: Embabel Agent.
- **FactoryPass**. The factory's run, as one Embabel agent: a run starts at the screen, and its `Stage`s take it from there to one of four goals. Library: Embabel Agent.
- **FrontMatter**. Splits an optional YAML front matter block from a markdown body. Library: SnakeYAML.
- **HumanBlock**. Reads `agent.md`'s `human` block: when the run stops for a person, the page they read, what they may decide, the answer form, and the inboxes the link goes to. Library: Spring Boot, Jackson.
- **HumanDesk**. Where a person's answer meets a run: finds the request a link's token opens, records the person's decision once beside the run's `PersonRequest`, which resuming the run settles, and issues a request a new link. Library: Embabel Agent.
- **HumanRequests**. Opens a request for a person when a pack's rule fires: renders its page from the step's values, issues its link, writes the request and the link's hash to the run's blackboard and the link's index, and holds the run at the request. Library: Embabel Agent.
- **LongTermReference**. What a pack's `long-term` block asks of long-term memory: the topic the prompt names it by, the least confidence and importance a proposition needs to be read, how many of the most important go in the prompt up front, and whether the model may search memory for more. Library: none.
- **Outcome**. What a run's pass ended with when it reached one of its goals: completed, escalated, failed or stopped, and why. Library: none.
- **PassEvents**. What the factory does when a run reaches a point someone should hear about: when it starts waiting for a person it sends the request's link and publishes the wait; when it completes it archives the run, copies the person's answers into its memory contexts, leaves what it learned in long-term memory, and publishes the outcome. Library: SLF4J, Embabel Agent, Jackson.
- **PassLimits**. The two limits a run's budget does not hold: the kill switch, and the run's deadline, wall time from its start less the time it waited for people's decisions. Library: Embabel Agent.
- **PassListener**. What a run's steps report for the factory's own meters, beside the events Embabel publishes. Library: none.
- **PassSettings**. The limits of one run that its steps check themselves; Embabel's budget enforces the rest. Library: none.
- **PassSteps**. What each stage of a run does. Library: Embabel Agent, Jackson.
- **PersonRequest**. What a run waits on while a person decides request `getPayload()`. Library: Embabel Agent, Jackson 2.
- **PriorAnswer**. An answer to the run's questions, kept on its blackboard: one a person gave this run, or one a memory context kept from an earlier run. Library: none.
- **QuestionsRequest**. What a run waits on while the readiness verdict of a round asks questions. Library: Embabel Agent, Jackson 2.
- **RunLearning**. What a run that completed leaves in long-term memory. Library: Embabel Agent.
- **RunLocks**. Serialises what this node does to one run: starting it, answering it, deciding its request and resuming it. Library: none.
- **RunOwner**. The person a run is for, as Embabel's process identities carry it. Library: Embabel Agent.
- **RunStart**. Written once, when a run starts: when it started, for its deadline and its status, the memory contexts it draws on and adds to when it completes, and the application it surveys. Library: none.
- **RunStates**. Reads where a run stands from its Embabel process. Library: Embabel Agent.
- **ScreenOverride**. Lets a named reviewer overrule the texts on one work that the `InputScreen` still refuses, then runs one pass. Library: Embabel Agent.
- **Stage**. Where a run's pass stands, as Embabel's state machine holds it: each stage's action returns the next stage, and Embabel hides the stage it leaves. Library: Embabel Agent, Jackson 2.
- **StepFailedException**. A failure whose kind and reason the factory decided where it happened, rather than by reading an exception afterwards: a tool past its call cap, an MCP call without its agent, or a provider module that knows its own errors. Library: Embabel Agent.
- **StepFailures**. Sorts what a step's try threw into the failure classes a run decides by, looking through wrapping exceptions for the first one it knows. Library: JDK HTTP client, Jakarta Validation, Spring AI, Spring Framework, Anthropic Java SDK, Embabel Agent, OpenAI Java SDK.
- **StepMemory**. What a step's prompt is given from long-term memory, as its pack's `long-term` block asks. Library: Embabel Agent.
- **StepModels**. Picks the model a step's prompt goes to, for the agent its pack names. Library: Embabel Agent.
- **StepTools**. Gives a step's prompt the tools `pack` lists, with the checks on how the model calls them. Library: Embabel Agent.
- **WaitSweeper**. Ends the wait of every run whose request for a person expired unanswered. Library: SLF4J, Embabel Agent.
- **WorkIdProcessIds**. Names each run's process after its work, which a run's tool-call context carries, so the process repository, the snapshot store and every API find a run by the work id it was started with. Library: Embabel Agent.

### Adapter: models and budgets

`com.davidparry.factory.adapter.llm` in `factory-core`

- **AgentCostBudget**. US dollars one agent may spend on one model over a rolling minute, day and month, counted at the model's `factory.models.prices`. Library: none.
- **AnthropicModels**. Claude models through Embabel's `AnthropicModelFactory`. Library: Spring AI, Embabel Agent.
- **CostBudget**. US dollars one model may spend over a rolling minute, day and month, by every agent together, counted at its `factory.models.prices`. Library: none.
- **FactoryRoleResolver**. What a role means for one call: the first of its candidates that is neither on cooldown nor over a spend budget. Library: SLF4J, Spring Framework, Embabel Agent.
- **InMemorySpendStore**. Spend in this process only, kept for the longest window, a month. Library: none.
- **JTokkitTokenEstimator**. Spring AI's JTokkit estimator on `o200k_base`: exact for OpenAI's current models, and a close stand-in for Qwen and Claude, for the prompt guard's estimate of what a call sends. Library: Embabel Agent, JTokkit, Spring AI.
- **ModelCatalog**. The models configuration names: each role's model and its fallbacks, and single agents' overrides. Library: none.
- **ModelCooldowns**. The models a failed call put on cooldown in this process, and until when. Library: none.
- **ModelEvents**. Learns from every model call Embabel makes: a call that failed because its model is down, rate limited, refusing the key or missing puts the model on cooldown, so the action's retry moves to the next model; a call that returned adds its tokens and cost to the spend budgets, under the agent the call ran for. Library: Embabel Agent.
- **ModelPrices**. What a model costs, in US dollars per million input and output tokens. Library: Embabel Agent.
- **ModelProvider**. The model providers an agent can run on: OpenAI, Anthropic and Ollama, whose support core brings, and ModelJars, whose support is in the `modeljars` module. Library: none.
- **ModelServices**. The Embabel `LlmService` for each configured model, built once by its provider's `ProviderModels`, and the `LlmOptions` that call it as configured. Library: Embabel Agent.
- **ModelSettings**. One model as configuration names it, with how to call it. Library: none.
- **OllamaModels**. Ollama models, each as an Embabel `SpringAiLlmService` over Spring AI's Ollama chat model. Library: Spring AI, Spring Framework, Micrometer, Embabel Agent.
- **OpenAiModels**. OpenAI models through Embabel's `OpenAiCompatibleModelFactory`; effort is the reasoning effort. Library: Embabel Agent.
- **PromptCache**. What an Anthropic model caches of a call: nothing, the tools and the system prompt, or the whole conversation, which suits an agent that calls tools and sends a growing conversation again and again. Library: none.
- **ProviderModels**. Builds Embabel `LlmService`s for one provider, from the factory's model settings. Library: Embabel Agent.
- **RoleStepModels**. Sends each step to its agent's role, which `FactoryRoleResolver` answers, under the agent's id so its calls count against the agent's budgets. Library: Embabel Agent.
- **SpendGuardRail**. Embabel's budget guardrail on one role's calls: it refuses a call, before it is sent, when the model the role would get has used up a spend budget. Library: Embabel Agent.
- **SpendLedger**. Each model's spend, and each agent's on it, in the `SpendStore` every instance shares, and whether a budget's window is used up. Library: none.
- **SpendStore**. The spend rows a ledger shared across processes keeps: each holds the tokens and micro-dollars of one spend under a key, and rows are read back by key from a moment on. Library: none.
- **SpendWindow**. The rolling windows token and cost budgets cap spend over, for a model or for one agent on it. Library: none.
- **TokenBudget**. Tokens one model may spend over a rolling minute, day and month, prompt and completion together, as `factory.models.token-budgets` sets them. Library: none.

### Adapter: tools

`com.davidparry.factory.adapter.tools` in `factory-core`

- **BoardTools**. Read-only access to the calling run's blackboard, for an agent whose prompt left something out. Library: Embabel Agent, Jackson.
- **CountedTool**. One tool as a step's model sees it: each call is counted under the tool's pack id, so `boardLast` counts as `board`, and its result is cut to the result cap before the model reads it, so one large result cannot push the rest of the conversation out of the window. Library: Embabel Agent.
- **FactoryMcpMeta**. What an MCP call's `params._meta` carries: the running agent and the call's id, and nothing else, so a work id, a requirement or a board object stays on the tool context. Library: Embabel Agent.
- **FactoryTools**. Gives a step's prompt the tools its pack lists, then every MCP tool, each counted, capped and cut as `CountedTool` does, and MCP calls guarded by `GuardedMcpTool`. Library: Embabel Agent.
- **GuardedMcpTool**. Refuses an MCP tool call whose tool context does not carry the agent running the step, before the call leaves the factory, and fails the step's try with `mcp-unverified`. Library: SLF4J, Embabel Agent.
- **ToolCalls**. How many times each tool ran during one try of a step. Library: none.
- **ToolTrace**. Hears each tool call a step's model makes: the arguments, what the tool returned, and what the model was shown after the result cap. Library: none.

### Adapter: the input screen

`com.davidparry.factory.adapter.screen` in `factory-core`

- **InputScreen**. Screens text sent to the factory before any agent reads it, by asking the Embabel decision service on the role the `ScreenQuestions`. Library: Embabel Agent.
- **PhraseDecisions**. The screen's decision service when `factory.screen.backend` is `phrases`: it looks for an instruction override from a fixed list, in any letter case, such as "ignore previous instructions" or "disregard the system prompt", and answers the `ScreenQuestions` with certainty, as an injection when one matches and as on-task otherwise. Library: Embabel Agent.
- **ScreenQuestions**. The three questions the input screen asks about a text, as an Embabel decision spec, and what their answers mean. Library: Embabel Agent.

### Adapter: asking a person

`com.davidparry.factory.adapter.human` in `factory-core`

- **AnswerForm**. The form a person answers a request with, as a JSON Schema and an RJSF uiSchema. Library: Jackson.
- **AnswerProblem**. One way an answer breaks its request's schema. Library: none.
- **AnswerReader**. Reads a person's answer against the schema its request was opened with. Library: JSON Schema Validator, Jackson.
- **EmailInbox**. A mailbox or distribution list: a text and HTML message with the facts and a button, marked `Auto-Submitted: auto-generated`, with no images or tracking. Library: Spring Framework, Jakarta Mail, Jackson.
- **EntraTokens**. An Entra app's client-credentials tokens, one per scope, kept until a minute before they expire. Library: Jackson.
- **HttpSend**. Posts a notice over HTTP and says what the reply means for another attempt: a 2xx was sent; a 429 is retried after its `Retry-After`; 408 and 5xx and a lost connection are retried; 400, 401, 403, 404 and any other 4xx are not, because the payload, credential or address is wrong. Library: JDK HTTP client.
- **HumanLinks**. The index that lets a link's token find its request: the Embabel context `human-link-<sha256>` holds a `LinkTarget`, then the link's `HumanDelivery` records. Library: Embabel Agent.
- **Inbox**. One named place a notice about a request goes: a Slack channel, a Teams chat, a mailbox, a webhook, the status topic, or this process's memory. Library: none.
- **InboxNotifier**. Sends each notice to the inboxes its request names, or to `factory.hitl.default-inboxes` when it names none, off the pass's thread, so sending never slows or fails a run. Library: SLF4J.
- **InboxSettings**. How one named inbox is reached in this environment. Library: none.
- **Inboxes**. Builds the inboxes `factory.hitl.inboxes` names, checked at startup: a known type and events, every URL on https, a Slack URL on `hooks.slack.com`, every named secret resolving, and a complete `entra` block wherever one is given. Library: JDK HTTP client, Spring Framework.
- **JsonSchemas**. Compiles the JSON Schemas a pack writes for a person's decision: draft 2020-12, with every `$ref` inside the schema itself, because a pack's schema never fetches from the network. Library: JSON Schema Validator, Jackson.
- **MarkdownPage**. A pack's Markdown page for a person's decision. Library: commonmark-java, Jackson.
- **MemoryInbox**. Keeps notices in this process, links included, for the local profile and the tests. Library: none.
- **NoticeFacts**. The fixed facts every inbox sends, in one order: what is needed, the agent, step and work, the rule that fired, and the expiry, or what was decided. Library: none.
- **NoticeListener**. Hears how each notice about a request went, for the notice meter. Library: none.
- **SchemaOutputCheck**. A rule's `when.output`: holds when the step's output, as JSON, matches the schema. Library: JSON Schema Validator, Jackson.
- **SecureRequestTokens**. Request ids and link tokens as random version 4 GUIDs, which `UUID.randomUUID()` draws from a `SecureRandom`. Library: none.
- **SlackInbox**. A Slack channel's incoming webhook. Library: Jackson.
- **StatusTopicInbox**. The status topic the factory already publishes to: naming this inbox adds the link to the run's waiting notice on Kafka, SNS or Pub/Sub. Library: none.
- **TeamsInbox**. A Teams chat or channel through a Workflows webhook, the "When a Teams webhook request is received" trigger, posting an Adaptive Card 1.5 with the facts and an `Action.OpenUrl` button. Library: Jackson.
- **WebhookInbox**. Any bus, relay or notification service that takes a webhook: a CloudEvents 1.0 JSON event, `com.davidparry.factory.human.request.opened` or `.decided`, signed per Standard Webhooks with `webhook-id`, the same on every attempt, `webhook-timestamp` and `webhook-signature`. Library: Jackson.

### Adapter: run snapshots and contexts

`com.davidparry.factory.adapter.memory` in `factory-core`

- **CheckedContexts**. A backend's contexts, whose failures name the context they were reading or writing and keep the driver's error as their cause, but never quote its objects. Library: Embabel Agent.
- **CheckedSnapshots**. A backend's snapshot store and index, whose failures name the process they were reading or writing and keep the driver's error as their cause, but never quote a payload. Library: Embabel Agent.
- **ContextCodec**. Writes a context's objects as JSON a backend can store, each with the name of its type, and reads them back. Library: Jackson, Embabel Agent.
- **ContextConflictException**. Another writer saved the context after it was read, so this save is refused. Library: none.
- **ContextUpdates**. Changes one context and saves it, reading it again when another writer saved it first, so every writer's objects end up in it. Library: Embabel Agent.
- **FactoryContext**. An Embabel context the factory's backends store: its objects, oldest first, and the version it was read at. Library: Embabel Agent.
- **InMemoryContexts**. Contexts in this JVM's memory, for local runs and tests. Library: Embabel Agent.
- **InMemorySnapshots**. Process snapshots in this JVM's memory, for local runs and tests. Library: Embabel Agent.
- **SnapshotFields**. An Embabel process snapshot as flat text fields, for a document or key-value backend: the payload in Base64, the times in ISO-8601 and the metadata as a JSON object. Library: Spring Framework, Jackson, Embabel Agent.
- **SnapshotIndex**. What a snapshot store can say about the processes it holds without restoring them: which are waiting, for the sweeper that ends a wait nobody answered in time. Library: none.

### Adapter: long-term memory on DICE

`com.davidparry.factory.adapter.longterm` in `factory-core`

- **AnswerProposer**. Each answer a person gave the run becomes a pinned proposition with full confidence: it is how things are done here until someone answers differently. Library: Embabel Agent, DICE.
- **DecisionProposer**. The run's newest readiness verdict becomes a proposition that fades: it records what was decided, which matters less as the product moves on. Library: Embabel Agent, DICE.
- **DreamLoop**. DICE's dream loop over long-term memory: the passes its orchestrator holds, run on a context once enough has changed there since its last cycle. Library: DICE.
- **FreshAi**. Embabel's `Ai`, taken afresh for every call. Library: Embabel Agent.
- **LongTermEmbeddings**. What long-term memory embeds propositions with: the embedding model Embabel names as its default, `embabel.models.default-embedding-model`. Library: SLF4J, Embabel Agent.
- **LongTermLearning**. Leaves what a completed run learned in each context it ran on. Library: SLF4J, Embabel Agent, DICE.
- **LongTermStepMemory**. Gives a step's prompt what its pack's `long-term` block reads, as a DICE `Memory` over the first context the run draws on: the most important propositions listed up front and, when the block asks for it, DICE's memory tool, which searches the rest by meaning and by words. Library: Embabel Agent, DICE.
- **Proposer**. What a completed run offers one of its contexts' long-term memory. Library: Embabel Agent, DICE.
- **PropositionCodec**. A DICE proposition as the JSON document a backend stores, and an embedding as the Base64 of its floats, little-endian; both read back as they were written. Library: Jackson, DICE.
- **StoredPropositionRepository**. A DICE proposition repository over a backend that keeps each proposition by its id, filed under its context, with the embedding of its text when there is an embedding model. Library: Embabel Agent, DICE.

### Adapter: improvement

`com.davidparry.factory.adapter.improvement` in `factory-core`

- **AgentImprovementWorkflow**. Judges a leased pass by running the `ImprovementAgent` on its replay, on the worker's thread. Library: SLF4J, Embabel Agent.
- **GitHubChangePublisher**. Opens a pull request on GitHub for an allowlisted edit. Library: Jackson.
- **HttpGitHubClient**. The GitHub REST API over `HttpClient`. Library: JDK HTTP client.
- **ImprovementAgent**. The improvement loop, as one Embabel agent: it triages a stopped pass, then drafts and reviews one allowlisted change in an Embabel `RepeatUntilAcceptable` loop of at most two drafts. Library: Embabel Agent.
- **ImprovementCase**. One stopped pass, as the improvement agent reads it. Library: none.
- **ImprovementSignal**. Wakes the improvement worker early. Library: none.
- **ImprovementSteps**. Triage, draft and review for one stopped pass: triage names the agent that failed and the kind of change, a publishable change is drafted and reviewed, and a draft the review or the path allowlist rejects is drafted once more with the rejection. Library: SLF4J, Embabel Agent.
- **ImprovementWorker**. Runs the improvement workflow on one daemon thread, off the factory run. Library: SLF4J, Spring Framework.
- **InMemoryImprovementStore**. The improvement store kept in this process. Library: none.
- **LocalChangeBackfill**. Gives judgments that were stored before local branches existed a branch and a diff. Library: SLF4J.
- **LocalChangeBranch**. Commits an allowlisted edit with git plumbing. Library: SLF4J.
- **LocalChanges**. Puts an accepted file edit on a local git branch and always returns a diff. Library: none.
- **ReplayRecorder**. Records each pass of a factory run for the improvement loop, from the events Embabel publishes: a pass opens on its first recorded turn, each model reply, tool call and screen decision is a turn, and the pass is left pending when the run waits, pauses or ends. Library: Micrometer, SLF4J, Jackson, Embabel Agent.

### Adapter: board events

`com.davidparry.factory.adapter.events` in `factory-core`

- **BoardEvent**. One object added to a run's Embabel blackboard, as every publisher sends it: which work it was added to, what it is, and which action added it. Library: none.
- **BoardEventCodec**. The JSON every board-event publisher sends, so a consumer reads one format whatever the backend. Library: Jackson.
- **BoardEventPublisher**. Publishes every object Embabel adds to a run's blackboard, encoded by `BoardEventCodec` and keyed by the run's work. Library: Micrometer, SLF4J, Jackson, Embabel Agent.

### Adapter: run messages

`com.davidparry.factory.adapter.messages` in `factory-core`

- **InMemoryRunIntake**. The local intake: messages stay in this process until something polls them. Library: none.
- **InMemoryRunNotice**. The local `RunNotice`: each status notice is kept in this process, in the order published, and `published()` returns them all; nothing outside the process hears of them. Library: none.
- **IntakeCodec**. The intake payload: an `IntakeMessage` as JSON. Library: Jackson.
- **IntakePoller**. Keeps the intake pump draining the run intake, at most 10 messages at a time, on one daemon thread until the context stops. Library: SLF4J, Spring Framework.
- **MessageQueue**. One queue of text bodies, such as the run intake queue. Library: none.
- **MessageTopic**. One topic, such as the run status topic: a subscriber listening when a body is published gets it once, with its exact text, in no guaranteed order. Library: none.
- **NoticeCodec**. The status payload: work, status and reason, and the request a run waiting for a person stops at. Library: Jackson 2, Jackson.
- **QueueRunIntake**. The `RunIntake` over a `MessageQueue`, used when the messages backend is not `local`. Library: none.
- **ThreadSleeper**. The `Sleeper` behind the intake poller's waits and the inbox notifier's retry pauses: it pauses the calling thread. Library: none.
- **TopicRunNotice**. The `RunNotice` used when the messages backend is not `local`: each status notice is published to one `MessageTopic` as its `NoticeCodec` JSON. Library: none.

### Adapter: run archive

`com.davidparry.factory.adapter.archive` in `factory-core`

- **ObjectRunArchive**. The `RunArchive` used when the archive backend is not `local`: one object per work in the `factory.archive.bucket` bucket, keyed by the work id. Library: none.
- **ObjectStore**. Text objects by bucket and key, such as the run archive in S3 or Cloud Storage. Library: none.

### Adapter: secrets

`com.davidparry.factory.adapter.secrets` in `factory-core`

- **EnvSecretSource**. Reads a secret from the process environment. Library: none.
- **SecretReader**. Reads named secrets from one secret store, such as AWS Secrets Manager or Google Secret Manager. Library: none.
- **StoredSecretSource**. Resolves a named secret through the secrets backend's `SecretReader`. Library: none.

### Adapter: AWS

`com.davidparry.factory.adapter.aws` in `backends/factory-aws`

- **AwsAutoConfiguration**. SQS and SNS for messages, S3 for the archive and Secrets Manager for secrets when their backend is `aws`, and DynamoDB for spend when its backend is `dynamodb`. Library: Spring Boot, Spring Framework.
- **AwsEndpoint**. The region, credentials and endpoint one AWS adapter uses. Library: AWS SDK.
- **AwsModule**. The aws module: messages on SQS and SNS, the archive on S3 and secrets on Secrets Manager as `aws`, and spend, run snapshots, contexts and long-term memory on DynamoDB as `dynamodb`. Library: none.
- **AwsProperties**. `factory.aws`: the region, credentials and endpoint the AWS adapters use. Library: Spring Boot.
- **AwsSecretReader**. The `SecretReader` on Secrets Manager: reads the string value of the secret with the given name. Library: AWS SDK.
- **DynamoContexts**. DynamoDB contexts: each context is one versioned document, its objects as one JSON array in the body. Library: AWS SDK, Embabel Agent.
- **DynamoItems**. Fields as DynamoDB items and back, such as a process snapshot's head, and the size DynamoDB counts for an item. Library: AWS SDK.
- **DynamoMemoryAutoConfiguration**. The DynamoDB adapters for each memory part whose backend is `dynamodb`, on the endpoint `factory.aws` names. Library: Spring Boot, Spring Framework, Embabel Agent, DICE.
- **DynamoMemoryProperties**. `factory.dynamodb.*`: the memory tables' names. Library: Spring Boot.
- **DynamoMemoryTables**. The DynamoDB tables the memory adapters share, named from one prefix. Library: AWS SDK.
- **DynamoPropositions**. DynamoDB propositions: each DICE proposition is an item in its context's partition, holding the proposition as JSON and the Base64 of its embedding, and an index item in its own partition names that context. Library: AWS SDK, Embabel Agent, DICE.
- **DynamoSnapshots**. Embabel process snapshots in DynamoDB: each process's newest snapshot is one versioned document, its fields in the head and its payload in the body. Library: AWS SDK, Embabel Agent.
- **DynamoSpendStore**. Spend rows in the DynamoDB table `factory-spend`, keyed by the ledger key and the time they were recorded. Library: AWS SDK.
- **S3ObjectStore**. The `ObjectStore` on S3 for the run archive: the bucket is named on each call, the key is the work id and the body is a summary of the completed run and its blackboard. Library: AWS SDK.
- **SnsMessageTopic**. The `MessageTopic` for run status notices on SNS. Library: AWS SDK.
- **SqsMessageQueue**. The `MessageQueue` for run intake on SQS. Library: AWS SDK.

### Adapter: GCP

`com.davidparry.factory.adapter.gcp` in `backends/factory-gcp`

- **FirestoreSpendStore**. Spend rows as Firestore documents under `spend`, each with a random id so processes recording at the same millisecond keep both rows. Library: Google Cloud Firestore, Google Auth Library.
- **GcpAutoConfiguration**. Pub/Sub for messages, Cloud Storage for the archive and Secret Manager for secrets when their backend is `gcp`, and Firestore for spend when its backend is `firestore`. Library: Google Auth Library, Spring Framework, Spring Boot, JDK HTTP client through GcpHttp.
- **GcpHttp**. One GCP REST API: an emulator, which serves every service on one endpoint without authentication, or one of Google's own, where each call carries the credentials' authorization. Library: JDK HTTP client, Google Auth Library.
- **GcpModule**. The gcp module: messages on Pub/Sub, the archive on Cloud Storage and secrets on Secret Manager as `gcp`, and spend on Firestore as `firestore`. Library: none.
- **GcpProperties**. `factory.gcp`: the project the GCP adapters use and, for an emulator, its endpoint. Library: Spring Boot.
- **GcpSecretReader**. The `SecretReader` on Secret Manager: reads the latest version of the named secret in the project. Library: JDK HTTP client through GcpHttp.
- **GcsObjectStore**. The `ObjectStore` on Cloud Storage for the run archive: the bucket is named on each call, the object name is the work id and the body is a summary of the completed run and its blackboard. Library: JDK HTTP client through GcpHttp.
- **PubSubMessageQueue**. The `MessageQueue` for run intake on Pub/Sub: a topic and a subscription to it, both named after the queue, which the constructor creates when they are missing. Library: JDK HTTP client through GcpHttp.
- **PubSubMessageTopic**. The `MessageTopic` for run status notices on Pub/Sub. Library: JDK HTTP client through GcpHttp.

### Adapter: Azure

`com.davidparry.factory.adapter.azure` in `backends/factory-azure`

- **AzureModule**. The azure module: Cosmos DB as `cosmos` for run snapshots, contexts and long-term memory. Library: none.
- **CosmosAccount**. The Cosmos DB account the memory adapters write to. Library: none.
- **CosmosContexts**. Cosmos DB contexts: one document per context, whose id is the context's, holding its version and its objects. Library: Embabel Agent.
- **CosmosMemoryAutoConfiguration**. The Cosmos DB adapters for each memory part whose backend is `cosmos`. Library: Spring Boot, Spring Framework, Embabel Agent, DICE.
- **CosmosMemoryContainers**. The Cosmos DB database and containers the memory adapters share. Library: Azure Cosmos DB SDK, Jackson 2.
- **CosmosMemoryProperties**. `factory.cosmos.*`: the database the memory containers live in. Library: Spring Boot.
- **CosmosPropositions**. Cosmos DB propositions: one document per DICE proposition, whose id is the proposition's, holding its context, the proposition as JSON and the Base64 of its embedding. Library: Azure Cosmos DB SDK, Embabel Agent, DICE.
- **CosmosSnapshots**. Embabel process snapshots in Cosmos DB: one document per process, its newest snapshot, whose id is the process id. Library: Azure Cosmos DB SDK, Embabel Agent.

### Adapter: JDBC

`com.davidparry.factory.adapter.jdbc` in `backends/factory-jdbc`

- **JdbcContexts**. Postgres contexts: one `memory_context` row per context, holding its version and its objects as one JSON array. Library: Spring Framework, JDBC, Embabel Agent.
- **JdbcImprovementStore**. Postgres improvement store: one row per pass, its replay, and its judgments. Library: JDBC, Spring Framework.
- **JdbcMemoryAutoConfiguration**. The Postgres adapters for each memory part whose backend is `jdbc`, on the `JdbcClient` and `TransactionTemplate` Boot builds from `spring.datasource.*`. Library: Spring Boot, Spring Framework, JDBC, Embabel Agent, DICE.
- **JdbcModule**. The jdbc module: run snapshots, contexts, long-term memory and the improvement replay, on Postgres. Library: none.
- **JdbcPropositions**. Postgres propositions: one `proposition` row per DICE proposition, holding it as a JSON document under its id and context, with the Base64 of its embedding beside it. Library: JDBC, Embabel Agent, DICE.
- **JdbcSnapshotIndex**. Reads the waiting processes off the `agent_process_snapshots` table Embabel's jdbc store writes. Library: JDBC, Embabel Agent.

### Adapter: Kafka

`com.davidparry.factory.adapter.kafka` in `backends/factory-kafka`

- **KafkaBackendProperties**. `factory.kafka`: the consumer group intake joins, the topic board events go to, and how long a send or a receive waits. Library: Spring Boot.
- **KafkaBoardEvents**. Board events on one Kafka topic, one for each object a run's steps add to its Embabel blackboard. Library: Micrometer, Jackson.
- **KafkaMessageQueue**. Run intake over one Kafka topic. Library: Apache Kafka client, SLF4J, Spring for Apache Kafka.
- **KafkaMessageTopic**. Run notices on one Kafka topic. Library: none.
- **KafkaMessagingAutoConfiguration**. Kafka for run intake and notices when messages use `kafka`, and for board events when `factory.memory.events.backends` lists it. Library: Micrometer, Jackson, Apache Kafka client, Spring Boot, Spring Framework, Spring for Apache Kafka.
- **KafkaModule**. The kafka module: run intake and notices, and board events, through Boot's Kafka clients. Library: none.
- **KafkaSender**. Sends text records and waits a bounded time for the broker to take each one, so no send holds up its caller for long. Library: Apache Kafka client, Spring for Apache Kafka.

### Adapter: ModelJars

`com.davidparry.factory.adapter.modeljars` in `backends/factory-modeljars`

- **ChatTemplates**. A chat template's forms with and without the thinking block. Library: Integrallis models.
- **ModelJarsAutoConfiguration**. The modeljars provider's models, built whenever the module is packaged, as core's providers' are: settings and packs choose a provider for each agent, so no backend names this one. Library: Micrometer, Spring Framework, Spring Boot.
- **ModelJarsCatalog**. The ModelJars markers on the classpath, looked up only by a marker's full coordinate, never by an alias or another version. Library: Integrallis models, ModelJars.
- **ModelJarsChatModel**. One Spring AI chat model for every model ModelJars runs, picked by the marker coordinate each request names. Library: Integrallis models, Micrometer, ModelJars, SLF4J, Spring AI.
- **ModelJarsChatOptions**. Spring AI's tool-calling options with the three modeljars reads from each request: `numCtx`, the window the model is opened with; `seed`, where its sampler starts; and `think`, which picks the chat template with or without the thinking block. Library: Spring AI.
- **ModelJarsDecisions**. The input screen's decision service when `factory.screen.backend` is `modeljars`: a model run inside this JVM by ModelJars as a decision runtime. Library: Embabel Agent, Integrallis models, ModelJars, SLF4J.
- **ModelJarsFailures**. What a ModelJars failure means to a step, and the JVM flags inference needs. Library: ModelJars.
- **ModelJarsModels**. Models run inside this JVM by ModelJars, each an Embabel `SpringAiLlmService` over the one `ModelJarsChatModel`, and named by the Maven coordinate of its marker JAR: `num-ctx` sizes the window and KV cache a model opens with, `seed` starts its sampler and `think` picks the chat template with or without the thinking block. Library: ModelJars, Spring AI, Embabel Agent.
- **ModelJarsModule**. The modeljars module: a model provider, which runs models inside this JVM as Embabel LLM services, and the screen's decision service, which judges text sent to the factory the same way. Library: none.
- **ModelJarsProperties**. `factory.modeljars.*`: how the models this JVM runs are shared between the steps that call them. Library: Spring Boot.
- **ModelJarsScreenAutoConfiguration**. The screen's decision service when `factory.screen.backend` is `modeljars`: the model `factory.screen.model` names, run as a decision runtime, and registered with Embabel under , the name `embabel.models.decision.roles.screen` gives the `screen` role. Library: Spring Boot, Spring Framework.
- **ModelJarsScreenProperties**. `factory.screen.*`: the model that screens text sent to the factory when the screen's backend is modeljars. Library: Spring Boot.

### Adapter: MongoDB

`com.davidparry.factory.adapter.mongodb` in `backends/factory-mongodb`

- **MongoContexts**. MongoDB contexts: one document per context, holding its version and its objects. Library: MongoDB Java driver, Embabel Agent.
- **MongoMemoryAutoConfiguration**. The MongoDB adapters for each memory part whose backend is `mongodb`, on the database Boot connects to from `spring.mongodb.*`. Library: Spring Boot, Spring Framework, Spring Data MongoDB, Embabel Agent, DICE.
- **MongoMemoryCollections**. The collections the memory adapters share, and their indexes. Library: MongoDB Java driver, Spring Data MongoDB.
- **MongoModule**. The mongodb module: run snapshots, contexts and long-term memory, through Boot's MongoDB client. Library: none.
- **MongoPropositions**. MongoDB propositions: one document per DICE proposition, keyed by its id, holding its context, the proposition as JSON and the Base64 of its embedding. Library: MongoDB Java driver, Embabel Agent, DICE.
- **MongoSnapshots**. Embabel process snapshots in MongoDB: one document per process, its newest snapshot, keyed by the process id. Library: MongoDB Java driver, Embabel Agent.

### Adapter: Obsidian

`com.davidparry.factory.adapter.obsidian` in `backends/factory-obsidian`

- **ObsidianBackendProperties**. `factory.obsidian.*`: which vault holds long-term memory, and the folder in it the factory owns. Library: Spring Boot.
- **ObsidianMemoryAutoConfiguration**. Long-term memory's DICE propositions in an Obsidian vault when that part's backend is `obsidian`, in the folder `factory.obsidian.vault` and `factory.obsidian.folder` name, embedded with Embabel's default embedding model. Library: Spring Boot, Spring Framework.
- **ObsidianModule**. The obsidian module: long-term memory only, as notes in a vault folder. Library: none.
- **ObsidianNotes**. A DICE proposition as an Obsidian note: YAML properties between two `---` lines, which Obsidian shows as the note's properties, then the statement as the note's body, exactly as it was stated. Library: Jackson, DICE.
- **ObsidianPropositions**. DICE propositions as notes in an Obsidian vault, one note per proposition in a folder per context. Library: SLF4J, Jackson, Embabel Agent, DICE.
- **ObsidianVault**. The factory's folder in a vault: a folder of notes per context, and a `.factory` folder, hidden from Obsidian, for the factory's own files: the write lock, the last access times and the embeddings. Library: none.
- **ObsidianVaultCheck**. Logs once the application is ready where long-term memory is kept and how many notes and contexts the factory's folder holds, warning about notes skipped as unreadable and about a folder the factory cannot read or write. Library: SLF4J, Spring Boot, Spring Framework.

### Adapter: Redis

`com.davidparry.factory.adapter.redis` in `backends/factory-redis`

- **RedisBackendProperties**. `factory.redis.*`: how the factory names its keys. Library: Spring Boot.
- **RedisContexts**. Redis contexts: each context is one hash under its hash tag, holding its version and its objects as one JSON array. Library: Spring Data Redis, Embabel Agent.
- **RedisKeys**. Redis key names, each starting with the configured prefix. Library: none.
- **RedisMemoryAutoConfiguration**. The Redis adapters for each part whose backend is `redis`, on the `StringRedisTemplate` and `RedisConnectionFactory` Boot builds from `spring.data.redis.*`. Library: Spring Boot, Spring Framework, Spring Data Redis, Embabel Agent, DICE.
- **RedisModule**. The redis module: run snapshots, contexts, long-term memory and model spend, through Boot's Redis client. Library: none.
- **RedisPersistenceCheck**. Warns once the application is ready if Redis says append-only persistence is off, since memory kept there then survives a restart only as far as Redis's last snapshot, and not at all when snapshots are off too. Library: SLF4J, Spring Boot, Spring Framework, Spring Data Redis.
- **RedisPropositions**. Redis propositions: a shared index maps each DICE proposition's id to its context, and each context keeps, under its hash tag, a hash of its propositions as JSON documents and a hash of their embeddings as Base64. Library: Spring Data Redis, Embabel Agent, DICE.
- **RedisSnapshots**. Embabel process snapshots in Redis: each process's newest snapshot is one hash under the process's hash tag, written by a script only while its version is still the one expected. Library: Spring Data Redis, Embabel Agent.
- **RedisSpendStore**. Token spend in one sorted set per key, scored by the moment in milliseconds. Library: Spring Data Redis.

### Adapter: YAML

`com.davidparry.factory.adapter.yaml` in `factory-core`

- **YamlBinding**. Binds parsed YAML onto records with Boot's `Binder`, the way `application.yml` is bound: relaxed names, so `read-all`, `read_all` and `readAll` are one key; Boot's conversions, so an enum is read regardless of case or dashes; and no key left unbound, so a misspelt key fails instead of being ignored. Library: Spring Boot, Spring Framework.

### Backend selection

`com.davidparry.factory.backend` in `factory-core`

- **BackendAutoConfigurationFilter**. Leaves out the Spring Boot auto-configuration a module's technology brings, such as the DataSource and Flyway for jdbc, unless some component uses one of that module's backends. Library: SLF4J, Spring Framework, Spring Boot.
- **BackendCheck**. Stops startup when a setting names a backend no packaged module provides for its component, before any bean is built, so the failure names the setting rather than a bean nobody declared. Library: Spring Framework.
- **BackendChoice**. The backends selected for one component and the setting that selected them. Library: none.
- **BackendComponent**. A part of the factory whose backend is chosen in configuration, such as the board, long-term memory, run messages or the input screen. Library: none.
- **BackendInfoContributor**. Adds `factory` to `/actuator/info`: the packaged backend modules under `modules`, and under `backends` the backend each component uses, or the list of event publishers. Library: Spring Boot.
- **BackendNotPackagedException**. A setting names a backend no packaged module provides for it. Library: none.
- **BackendNotPackagedFailureAnalyzer**. Prints a `BackendNotPackagedException` as the setting at fault and the fix, not a stack trace. Library: Spring Boot.
- **BackendSelection**. The backend each component uses, read from configuration in the order `BackendComponent` describes. Library: Spring Boot, Spring Framework.
- **ConditionalOnBackend**. Builds a bean or reads a configuration only when a component uses one of the named backends. Library: Spring Framework.
- **CoreModule**. The backends core provides with no module packaged: `memory` for the memory parts and spend, `local` for messages, archive and secrets, no event publisher, `phrases` for a screen that only looks for instruction overrides from its fixed list, and `memory` for the improvement replay. Library: none.
- **FactoryModule**. What one packaged module provides. Library: none.
- **FactoryModules**. The modules packaged with the application, core first and the rest by name. Library: none.
- **OnBackendCondition**. Evaluates `ConditionalOnBackend` against the `BackendSelection`. Library: Spring Boot, Spring Framework.

### Configuration

`com.davidparry.factory.config` in `factory-core`

- **BackendConfig**. Backend selection: the startup check that every selected backend is packaged, and what `/actuator/info` reports about modules and backends. Library: Spring Framework.
- **CloudConfig**. The run's intake, notices, archive and secret source, the `InputScreen` for text sent to the factory, and the `IntakePump` that turns each intake message into a run's start or answer. Library: Spring Framework, Spring Boot, Jackson.
- **CloudProperties**. The queue, topic and bucket names the run's messages and archive use on any backend other than `local`: every messages module reads `factory.messages.queue` and `factory.messages.topic`, and `CloudConfig` archives into `factory.archive.bucket`. Library: Spring Boot.
- **ContextProperties**. `factory.context`: what a step's tools may put in front of its model. Library: Spring Boot.
- **GovernanceProperties**. `factory.governance`: the person accountable for this deployment, and whether the `KillSwitch` starts engaged. Library: Spring Boot.
- **HitlConfig**. A person in the loop: the inboxes a request's link is sent to, the desk a person's answer is recorded at, which answers the run's Embabel wait, and the sweep that expires a wait nobody answered. Library: SLF4J, Spring Framework, Spring Boot, Embabel Agent.
- **HitlProperties**. `factory.hitl`: where the page a person answers a request on is hosted, and how each inbox a pack's `human` block names is reached in this environment. Library: Spring Boot.
- **ImprovementConfig**. The replay of finished passes, recorded from Embabel's events, and the worker that judges them off the factory's thread with the `factory-improvement` agent. Library: Spring Framework, Spring Boot, Jackson, Micrometer, Embabel Agent.
- **ImprovementProperties**. How long a finished pass's replay is kept, and whether a code or configuration judgment opens a remote pull request. Library: Spring Boot.
- **LlmConfig**. The models, as Embabel calls them: an Embabel `LlmService` per configured model, built by its provider's factory at startup and registered with Embabel, and the `FactoryRoleResolver` that answers each agent's role with the first of its models that is neither cooling down nor over budget. Library: Spring AI, Spring Framework, Spring Boot, Micrometer, Embabel Agent.
- **LongTermConfig**. Long-term memory, as DICE keeps it in the `long-term` backend. Library: Spring Framework, Spring Boot, Embabel Agent, DICE.
- **LongTermProperties**. `factory.memory.long-term`: how the propositions a completed run leaves are weighed, when DICE's dream loop consolidates a context, and how much one memory search returns. Library: Spring Boot.
- **MemoryConfig**. Where runs and contexts are kept, whichever backend holds each. Library: Spring Boot, Spring Framework, Jackson, Embabel Agent.
- **MemoryProperties**. `factory.memory`: whether board events carry each object's payload. Library: Spring Boot.
- **ModelsProperties**. `factory.models`: the model each role runs on and the fallbacks tried after it, overrides for single agents, each priced model's prices, how long a failed model cools down, and the spend budgets. Library: Spring Boot.
- **RunConfig**. Runs, as Embabel agent processes: the packs each step reads, the steps the `factory-pass` agent's stages call, the run's budget and limits, the tools a step may call, and the `Runs` that start, answer and resume a run by its work id, which is its process id. Library: Spring AI, Spring Framework, Spring Boot, Jackson, Embabel Agent.
- **RunProperties**. `factory.runs`: when a run stops, and how each step retries. Library: Spring Boot, Embabel Agent.

### Admin

`com.davidparry.factory.admin` in `factory-app`

- **AdminConfig**. The admin API's token gate. Library: Spring Boot, Spring Framework.
- **AdminController**. The admin API for the factory: passes, their replay, and the judgments and pull requests that came out of them. Library: Spring Framework, Jackson, Embabel Agent, DICE, Micrometer.
- **AdminTokenFilter**. Requires `factory.admin.token` as a bearer token on `/api/admin`. Library: Spring Boot, Spring Framework.
- **ContextAdminController**. Replaces or deletes an Embabel memory context. Library: Spring Framework, Jackson, Embabel Agent, DICE.
- **GovernanceController**. The kill switch for this process. Library: Spring Framework.
- **HumanRequestController**. The requests a run asked people, for the admin work page: where each stands, its decision, and how each notice about it went. Library: Spring Framework.
- **MemoryViews**. How the admin API shows a run's blackboard, a memory context and the long-term propositions of contexts. Library: Jackson, Embabel Agent, DICE.
- **PrometheusClient**. Reads every series and alert a Prometheus server has stored. Library: JDK HTTP client, Jackson.
- **PrometheusController**. The Prometheus tab. Library: Spring Framework.
- **PrometheusReadConfig**. The client that reads `factory.prometheus.url`. Library: JDK HTTP client, Spring Framework, Jackson.
- **RunController**. Starts a run and sends the answer that resumes a waiting one. Library: Spring Framework.
- **RunTokenFilter**. Requires `factory.runs.token` as a bearer token on `/api/runs`. Library: Spring Boot, Spring Framework.
- **ScreenOverrideController**. A person overrules the texts on one work that the screen still refuses, and the run is driven again. Library: Spring Framework.

### The request page's API

`com.davidparry.factory.hitl` in `factory-app`

- **HitlApiConfig**. The HITL API's headers, and its errors as problem details, ahead of the admin API's plain-string errors, which keep applying everywhere else. Library: Spring Framework.
- **HitlController**. The page a person answers a request on calls this, with the link's GUID as a bearer token. Library: SLF4J, Spring Framework, Spring Boot, Jackson.
- **HitlHeaders**. Every reply under `/api/hitl` is kept out of caches, sends no referrer, and asks search engines not to index it, whatever produced it, because a request's page is a capability. Library: Spring Framework, Spring Boot.

### Observability

`com.davidparry.factory.observability` in `factory-core`

- **AppMeters**. Names of the meters this application owns, and the only tag keys they may carry. Library: Micrometer.
- **FactoryMeters**. The factory's own meters, from what its steps report and from the events Embabel publishes for each run: the screen, tries and guardrails, people's requests and decisions, objects added to a run's blackboard, and the status a run enters. Library: Micrometer, Embabel Agent.
- **MeteredNoticeListener**. Counts each notice about a request on `AppMeters.HUMAN_NOTICE`, tagged with the inbox `type`, the `outcome`, `delivered` or `failed`, and the last attempt's `error`, such as `http-429` or `smtp-535`. Library: Micrometer.
- **MetricTagGuard**. Keeps unbounded tag keys off application meters. Library: Micrometer.
- **ObservabilityConfig**. The factory's meters: the listener that meters runs, their steps, models and people's requests, the one that meters notices to people, a registry filter that drops any application meter with a tag key outside `AppMeters.ALLOWED_TAG_KEYS`, and the `application` and `cloud` tags on every meter. Library: Micrometer, Spring Framework, Spring Boot.

### Agent packs

Prompt packs owned by this repository, loaded by AgentPacks. Not a library.

- **readiness**. Judges a requirements document and returns a ReadinessVerdict. Model role decision. Files: `factory-core/src/main/resources/agents/readiness/agent.md`, `factory-core/src/main/resources/prompts/readiness.jinja` and `factory-core/src/main/resources/prompts/readiness.system.jinja`.
- **design-components**. Drafts components that cite requirement ids. Model role design. Files: `factory-core/src/main/resources/agents/design-components/agent.md` and `factory-core/src/main/resources/prompts/design.components.jinja`.
- **design.risks**. Lists risks implied by the requirements. Model role design. Files: `factory-core/src/main/resources/agents/design.risks/agent.md` and `factory-core/src/main/resources/prompts/design.risks.jinja`.
- **design.task-plan**. Lists tasks, each citing a requirement id. Model role design. Files: `factory-core/src/main/resources/agents/design.task-plan/agent.md` and `factory-core/src/main/resources/prompts/design.task-plan.jinja`.
- **traceability**. Lists the requirement ids the component draft covers. Model role decision. Files: `factory-core/src/main/resources/agents/traceability/agent.md` and `factory-core/src/main/resources/prompts/traceability.jinja`.
- **improvement.draft**. Drafts one allowlisted file change for the agent triage named. Model role decision. Files: `factory-core/src/main/resources/agents/improvement.draft/agent.md` and `factory-core/src/main/resources/prompts/improvement.draft.jinja`.
- **improvement.review**. Accepts a drafted fix only when every path is allowed and the draft answers the failure. Model role decision. Files: `factory-core/src/main/resources/agents/improvement.review/agent.md` and `factory-core/src/main/resources/prompts/improvement.review.jinja`.
- **improvement.triage**. Names the agent whose reply stopped a pass, how it failed, and what kind of change would fix it. Model role decision. Files: `factory-core/src/main/resources/agents/improvement.triage/agent.md` and `factory-core/src/main/resources/prompts/improvement.triage.jinja`.
- **design.technical**. The message gives the requirements, the component draft, the task plan, the ids the trace covers, and a survey of the application the run points at. Model role design. Files: `factory-core/src/main/resources/agents/design.technical/agent.md` and `factory-core/src/main/resources/prompts/design.technical.jinja`.

Project types cataloged: 361.
