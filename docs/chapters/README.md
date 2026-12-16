# Chapters

One chapter for every part of the project: each Maven module; each project type in [the component catalog](../component-catalog.md), with the contract suites and test support every backend's tests use; each agent pack; each configuration file, migration, behavior spec, deployment and monitoring file; each E2E and live suite; and the build. A library type has no chapter of its own: its explanation is repeated in every chapter whose type imports it, and Embabel and DICE are explained piece by piece. Each chapter ends with three training questions and their answers; a chapter whose code uses Embabel or DICE, and each agent pack's, adds a fourth on the Embabel pieces it runs on and where. [The Embabel course](../embabel.md) teaches those pieces in the order a pass meets them.

Every `mvn package` regenerates these pages from the code with [Chapters.java](../../factory-app/src/docs/Chapters.java). A chapter's prose is its source's own comment: a type's Javadoc, a POM's description, a file's header comment or a feature's description. So a correction belongs in the source, not here, and a project file that no chapter covers fails the build.

Modules: 14. Project types: 378. Agent packs: 9. Project files, suites and build tools: 71.

## Modules

Each Maven module, from its POM: what it holds, what it uses and what it registers.

- [factory-springai](modules/factory-springai.md)
- [factory-core](modules/factory-core.md)
- [factory-test-contracts](modules/factory-test-contracts.md)
- [factory-backends](modules/factory-backends.md)
- [factory-jdbc](modules/factory-jdbc.md)
- [factory-aws](modules/factory-aws.md)
- [factory-gcp](modules/factory-gcp.md)
- [factory-kafka](modules/factory-kafka.md)
- [factory-redis](modules/factory-redis.md)
- [factory-mongodb](modules/factory-mongodb.md)
- [factory-azure](modules/factory-azure.md)
- [factory-obsidian](modules/factory-obsidian.md)
- [factory-modeljars](modules/factory-modeljars.md)
- [factory-app](modules/factory-app.md)

## Application

`com.davidparry.factory` in `factory-app`

- [FactoryApplication](FactoryApplication.md)

## Domain

`com.davidparry.factory.domain` in `factory-core`

- [package-info](domain/package-info.md)

## Domain: agents

`com.davidparry.factory.domain.agent` in `factory-core`

- [AgentId](domain/agent/AgentId.md)
- [AskCondition](domain/agent/AskCondition.md)
- [AskKind](domain/agent/AskKind.md)
- [AskRule](domain/agent/AskRule.md)
- [HumanOutcome](domain/agent/HumanOutcome.md)
- [HumanPage](domain/agent/HumanPage.md)
- [HumanRulebook](domain/agent/HumanRulebook.md)
- [HumanRules](domain/agent/HumanRules.md)
- [ModelRole](domain/agent/ModelRole.md)
- [OutputCheck](domain/agent/OutputCheck.md)
- [PageValues](domain/agent/PageValues.md)
- [ReasonCode](domain/agent/ReasonCode.md)
- [Sleeper](domain/agent/Sleeper.md)
- [StepAttempt](domain/agent/StepAttempt.md)
- [StepFailure](domain/agent/StepFailure.md)
- [StepKey](domain/agent/StepKey.md)
- [TryLimit](domain/agent/TryLimit.md)
- [package-info](domain/agent/package-info.md)

## Domain: runs

`com.davidparry.factory.domain.run` in `factory-core`

- [HumanDecision](domain/run/HumanDecision.md)
- [HumanDelivery](domain/run/HumanDelivery.md)
- [HumanLink](domain/run/HumanLink.md)
- [HumanNotice](domain/run/HumanNotice.md)
- [HumanNotifier](domain/run/HumanNotifier.md)
- [HumanRequest](domain/run/HumanRequest.md)
- [HumanRequestStatus](domain/run/HumanRequestStatus.md)
- [IntakeMessage](domain/run/IntakeMessage.md)
- [IntakePump](domain/run/IntakePump.md)
- [KillSwitch](domain/run/KillSwitch.md)
- [LinkTarget](domain/run/LinkTarget.md)
- [RequestTokens](domain/run/RequestTokens.md)
- [RiskTier](domain/run/RiskTier.md)
- [RunArchive](domain/run/RunArchive.md)
- [RunGovernance](domain/run/RunGovernance.md)
- [RunIntake](domain/run/RunIntake.md)
- [RunNotice](domain/run/RunNotice.md)
- [RunRequest](domain/run/RunRequest.md)
- [RunResult](domain/run/RunResult.md)
- [RunState](domain/run/RunState.md)
- [RunStatus](domain/run/RunStatus.md)
- [Runs](domain/run/Runs.md)
- [ScreenDecision](domain/run/ScreenDecision.md)
- [ScreenListener](domain/run/ScreenListener.md)
- [SecretSource](domain/run/SecretSource.md)
- [StatusNotice](domain/run/StatusNotice.md)
- [UnownedStart](domain/run/UnownedStart.md)
- [package-info](domain/run/package-info.md)

## Domain: design

`com.davidparry.factory.domain.design` in `factory-core`

- [ApplicationSurvey](domain/design/ApplicationSurvey.md)
- [CitesRequirements](domain/design/CitesRequirements.md)
- [ComponentDraft](domain/design/ComponentDraft.md)
- [CoversDraft](domain/design/CoversDraft.md)
- [DesignGuard](domain/design/DesignGuard.md)
- [FitsApplication](domain/design/FitsApplication.md)
- [RiskList](domain/design/RiskList.md)
- [TaskPlan](domain/design/TaskPlan.md)
- [TaskPlanGuard](domain/design/TaskPlanGuard.md)
- [TechnicalDesign](domain/design/TechnicalDesign.md)
- [TechnicalDesignDocument](domain/design/TechnicalDesignDocument.md)
- [TechnicalDesignGuard](domain/design/TechnicalDesignGuard.md)
- [TraceabilityGuard](domain/design/TraceabilityGuard.md)
- [TraceabilityReport](domain/design/TraceabilityReport.md)
- [TracesToDraft](domain/design/TracesToDraft.md)
- [package-info](domain/design/package-info.md)

## Domain: readiness

`com.davidparry.factory.domain.readiness` in `factory-core`

- [GoldenCase](domain/readiness/GoldenCase.md)
- [ReadinessGuard](domain/readiness/ReadinessGuard.md)
- [ReadinessStatus](domain/readiness/ReadinessStatus.md)
- [ReadinessVerdict](domain/readiness/ReadinessVerdict.md)
- [RequirementsDocument](domain/readiness/RequirementsDocument.md)
- [package-info](domain/readiness/package-info.md)

## Domain: work and context ids

`com.davidparry.factory.domain.memory` in `factory-core`

- [ContextId](domain/memory/ContextId.md)
- [Producer](domain/memory/Producer.md)
- [WorkId](domain/memory/WorkId.md)
- [package-info](domain/memory/package-info.md)

## Domain: improvement

`com.davidparry.factory.domain.improvement` in `factory-core`

- [ChangeKind](domain/improvement/ChangeKind.md)
- [FileEdit](domain/improvement/FileEdit.md)
- [ImprovementStore](domain/improvement/ImprovementStore.md)
- [ImprovementWorkflow](domain/improvement/ImprovementWorkflow.md)
- [Judgment](domain/improvement/Judgment.md)
- [LeasedPass](domain/improvement/LeasedPass.md)
- [PassView](domain/improvement/PassView.md)
- [PublishResult](domain/improvement/PublishResult.md)
- [ReplayTurn](domain/improvement/ReplayTurn.md)
- [TurnDraft](domain/improvement/TurnDraft.md)
- [TurnKind](domain/improvement/TurnKind.md)
- [Verdict](domain/improvement/Verdict.md)
- [package-info](domain/improvement/package-info.md)

## Adapter: the factory pass on Embabel

`com.davidparry.factory.adapter.pass` in `factory-core`

- [AgentPack](adapter/pass/AgentPack.md)
- [AgentPacks](adapter/pass/AgentPacks.md)
- [ApplicationSources](adapter/pass/ApplicationSources.md)
- [ContextPromotion](adapter/pass/ContextPromotion.md)
- [DesignChecks](adapter/pass/DesignChecks.md)
- [DesignDocuments](adapter/pass/DesignDocuments.md)
- [EmbabelRuns](adapter/pass/EmbabelRuns.md)
- [FactoryPass](adapter/pass/FactoryPass.md)
- [FrontMatter](adapter/pass/FrontMatter.md)
- [HumanBlock](adapter/pass/HumanBlock.md)
- [HumanDesk](adapter/pass/HumanDesk.md)
- [HumanRequests](adapter/pass/HumanRequests.md)
- [LongTermReference](adapter/pass/LongTermReference.md)
- [Outcome](adapter/pass/Outcome.md)
- [PassEvents](adapter/pass/PassEvents.md)
- [PassLimits](adapter/pass/PassLimits.md)
- [PassListener](adapter/pass/PassListener.md)
- [PassSettings](adapter/pass/PassSettings.md)
- [PassSteps](adapter/pass/PassSteps.md)
- [PersonRequest](adapter/pass/PersonRequest.md)
- [PriorAnswer](adapter/pass/PriorAnswer.md)
- [QuestionsRequest](adapter/pass/QuestionsRequest.md)
- [RunLearning](adapter/pass/RunLearning.md)
- [RunLocks](adapter/pass/RunLocks.md)
- [RunOwner](adapter/pass/RunOwner.md)
- [RunStart](adapter/pass/RunStart.md)
- [RunStates](adapter/pass/RunStates.md)
- [ScreenOverride](adapter/pass/ScreenOverride.md)
- [Stage](adapter/pass/Stage.md)
- [StepFailedException](adapter/pass/StepFailedException.md)
- [StepFailures](adapter/pass/StepFailures.md)
- [StepMemory](adapter/pass/StepMemory.md)
- [StepModels](adapter/pass/StepModels.md)
- [StepTools](adapter/pass/StepTools.md)
- [WaitSweeper](adapter/pass/WaitSweeper.md)
- [WorkIdProcessIds](adapter/pass/WorkIdProcessIds.md)

## Adapter: models and budgets

`com.davidparry.factory.adapter.llm` in `factory-core`

- [AgentCostBudget](adapter/llm/AgentCostBudget.md)
- [AnthropicModels](adapter/llm/AnthropicModels.md)
- [CostBudget](adapter/llm/CostBudget.md)
- [FactoryRoleResolver](adapter/llm/FactoryRoleResolver.md)
- [InMemorySpendStore](adapter/llm/InMemorySpendStore.md)
- [JTokkitTokenEstimator](adapter/llm/JTokkitTokenEstimator.md)
- [ModelCatalog](adapter/llm/ModelCatalog.md)
- [ModelCooldowns](adapter/llm/ModelCooldowns.md)
- [ModelEvents](adapter/llm/ModelEvents.md)
- [ModelPrices](adapter/llm/ModelPrices.md)
- [ModelProvider](adapter/llm/ModelProvider.md)
- [ModelServices](adapter/llm/ModelServices.md)
- [ModelSettings](adapter/llm/ModelSettings.md)
- [OllamaModels](adapter/llm/OllamaModels.md)
- [OpenAiModels](adapter/llm/OpenAiModels.md)
- [PromptCache](adapter/llm/PromptCache.md)
- [ProviderModels](adapter/llm/ProviderModels.md)
- [RoleStepModels](adapter/llm/RoleStepModels.md)
- [SpendGuardRail](adapter/llm/SpendGuardRail.md)
- [SpendLedger](adapter/llm/SpendLedger.md)
- [SpendStore](adapter/llm/SpendStore.md)
- [SpendWindow](adapter/llm/SpendWindow.md)
- [TokenBudget](adapter/llm/TokenBudget.md)

## Adapter: tools

`com.davidparry.factory.adapter.tools` in `factory-core`

- [BoardTools](adapter/tools/BoardTools.md)
- [CountedTool](adapter/tools/CountedTool.md)
- [FactoryMcpMeta](adapter/tools/FactoryMcpMeta.md)
- [FactoryTools](adapter/tools/FactoryTools.md)
- [GuardedMcpTool](adapter/tools/GuardedMcpTool.md)
- [ToolCalls](adapter/tools/ToolCalls.md)
- [ToolTrace](adapter/tools/ToolTrace.md)

## Adapter: the input screen

`com.davidparry.factory.adapter.screen` in `factory-core`

- [InputScreen](adapter/screen/InputScreen.md)
- [PhraseDecisions](adapter/screen/PhraseDecisions.md)
- [ScreenQuestions](adapter/screen/ScreenQuestions.md)

## Adapter: asking a person

`com.davidparry.factory.adapter.human` in `factory-core`

- [AnswerForm](adapter/human/AnswerForm.md)
- [AnswerProblem](adapter/human/AnswerProblem.md)
- [AnswerReader](adapter/human/AnswerReader.md)
- [EmailInbox](adapter/human/EmailInbox.md)
- [EntraTokens](adapter/human/EntraTokens.md)
- [HttpSend](adapter/human/HttpSend.md)
- [HumanLinks](adapter/human/HumanLinks.md)
- [Inbox](adapter/human/Inbox.md)
- [InboxNotifier](adapter/human/InboxNotifier.md)
- [InboxSettings](adapter/human/InboxSettings.md)
- [Inboxes](adapter/human/Inboxes.md)
- [JsonSchemas](adapter/human/JsonSchemas.md)
- [MarkdownPage](adapter/human/MarkdownPage.md)
- [MemoryInbox](adapter/human/MemoryInbox.md)
- [NoticeFacts](adapter/human/NoticeFacts.md)
- [NoticeListener](adapter/human/NoticeListener.md)
- [SchemaOutputCheck](adapter/human/SchemaOutputCheck.md)
- [SecureRequestTokens](adapter/human/SecureRequestTokens.md)
- [SlackInbox](adapter/human/SlackInbox.md)
- [StatusTopicInbox](adapter/human/StatusTopicInbox.md)
- [TeamsInbox](adapter/human/TeamsInbox.md)
- [WebhookInbox](adapter/human/WebhookInbox.md)

## Adapter: run snapshots and contexts

`com.davidparry.factory.adapter.memory` in `factory-core`

- [CheckedContexts](adapter/memory/CheckedContexts.md)
- [CheckedSnapshots](adapter/memory/CheckedSnapshots.md)
- [ContextCodec](adapter/memory/ContextCodec.md)
- [ContextConflictException](adapter/memory/ContextConflictException.md)
- [ContextUpdates](adapter/memory/ContextUpdates.md)
- [FactoryContext](adapter/memory/FactoryContext.md)
- [InMemoryContexts](adapter/memory/InMemoryContexts.md)
- [InMemorySnapshots](adapter/memory/InMemorySnapshots.md)
- [SnapshotFields](adapter/memory/SnapshotFields.md)
- [SnapshotIndex](adapter/memory/SnapshotIndex.md)

## Adapter: long-term memory on DICE

`com.davidparry.factory.adapter.longterm` in `factory-core`

- [AnswerProposer](adapter/longterm/AnswerProposer.md)
- [DecisionProposer](adapter/longterm/DecisionProposer.md)
- [DreamLoop](adapter/longterm/DreamLoop.md)
- [FreshAi](adapter/longterm/FreshAi.md)
- [LongTermEmbeddings](adapter/longterm/LongTermEmbeddings.md)
- [LongTermLearning](adapter/longterm/LongTermLearning.md)
- [LongTermStepMemory](adapter/longterm/LongTermStepMemory.md)
- [Proposer](adapter/longterm/Proposer.md)
- [PropositionCodec](adapter/longterm/PropositionCodec.md)
- [StoredPropositionRepository](adapter/longterm/StoredPropositionRepository.md)

## Adapter: improvement

`com.davidparry.factory.adapter.improvement` in `factory-core`

- [AgentImprovementWorkflow](adapter/improvement/AgentImprovementWorkflow.md)
- [GitHubChangePublisher](adapter/improvement/GitHubChangePublisher.md)
- [HttpGitHubClient](adapter/improvement/HttpGitHubClient.md)
- [ImprovementAgent](adapter/improvement/ImprovementAgent.md)
- [ImprovementCase](adapter/improvement/ImprovementCase.md)
- [ImprovementSignal](adapter/improvement/ImprovementSignal.md)
- [ImprovementSteps](adapter/improvement/ImprovementSteps.md)
- [ImprovementWorker](adapter/improvement/ImprovementWorker.md)
- [InMemoryImprovementStore](adapter/improvement/InMemoryImprovementStore.md)
- [LocalChangeBackfill](adapter/improvement/LocalChangeBackfill.md)
- [LocalChangeBranch](adapter/improvement/LocalChangeBranch.md)
- [LocalChanges](adapter/improvement/LocalChanges.md)
- [ReplayRecorder](adapter/improvement/ReplayRecorder.md)

## Adapter: board events

`com.davidparry.factory.adapter.events` in `factory-core`

- [BoardEvent](adapter/events/BoardEvent.md)
- [BoardEventCodec](adapter/events/BoardEventCodec.md)
- [BoardEventPublisher](adapter/events/BoardEventPublisher.md)

## Adapter: run messages

`com.davidparry.factory.adapter.messages` in `factory-core`

- [InMemoryRunIntake](adapter/messages/InMemoryRunIntake.md)
- [InMemoryRunNotice](adapter/messages/InMemoryRunNotice.md)
- [IntakeCodec](adapter/messages/IntakeCodec.md)
- [IntakePoller](adapter/messages/IntakePoller.md)
- [MessageQueue](adapter/messages/MessageQueue.md)
- [MessageTopic](adapter/messages/MessageTopic.md)
- [NoticeCodec](adapter/messages/NoticeCodec.md)
- [QueueRunIntake](adapter/messages/QueueRunIntake.md)
- [ThreadSleeper](adapter/messages/ThreadSleeper.md)
- [TopicRunNotice](adapter/messages/TopicRunNotice.md)

## Adapter: run archive

`com.davidparry.factory.adapter.archive` in `factory-core`

- [ObjectRunArchive](adapter/archive/ObjectRunArchive.md)
- [ObjectStore](adapter/archive/ObjectStore.md)

## Adapter: secrets

`com.davidparry.factory.adapter.secrets` in `factory-core`

- [EnvSecretSource](adapter/secrets/EnvSecretSource.md)
- [SecretReader](adapter/secrets/SecretReader.md)
- [StoredSecretSource](adapter/secrets/StoredSecretSource.md)

## Adapter: AWS

`com.davidparry.factory.adapter.aws` in `backends/factory-aws`

- [AwsAutoConfiguration](adapter/aws/AwsAutoConfiguration.md)
- [AwsEndpoint](adapter/aws/AwsEndpoint.md)
- [AwsModule](adapter/aws/AwsModule.md)
- [AwsProperties](adapter/aws/AwsProperties.md)
- [AwsSecretReader](adapter/aws/AwsSecretReader.md)
- [DynamoContexts](adapter/aws/DynamoContexts.md)
- [DynamoItems](adapter/aws/DynamoItems.md)
- [DynamoMemoryAutoConfiguration](adapter/aws/DynamoMemoryAutoConfiguration.md)
- [DynamoMemoryProperties](adapter/aws/DynamoMemoryProperties.md)
- [DynamoMemoryTables](adapter/aws/DynamoMemoryTables.md)
- [DynamoPropositions](adapter/aws/DynamoPropositions.md)
- [DynamoSnapshots](adapter/aws/DynamoSnapshots.md)
- [DynamoSpendStore](adapter/aws/DynamoSpendStore.md)
- [S3ObjectStore](adapter/aws/S3ObjectStore.md)
- [SnsMessageTopic](adapter/aws/SnsMessageTopic.md)
- [SqsMessageQueue](adapter/aws/SqsMessageQueue.md)

## Adapter: GCP

`com.davidparry.factory.adapter.gcp` in `backends/factory-gcp`

- [FirestoreSpendStore](adapter/gcp/FirestoreSpendStore.md)
- [GcpAutoConfiguration](adapter/gcp/GcpAutoConfiguration.md)
- [GcpHttp](adapter/gcp/GcpHttp.md)
- [GcpModule](adapter/gcp/GcpModule.md)
- [GcpProperties](adapter/gcp/GcpProperties.md)
- [GcpSecretReader](adapter/gcp/GcpSecretReader.md)
- [GcsObjectStore](adapter/gcp/GcsObjectStore.md)
- [PubSubMessageQueue](adapter/gcp/PubSubMessageQueue.md)
- [PubSubMessageTopic](adapter/gcp/PubSubMessageTopic.md)

## Adapter: Azure

`com.davidparry.factory.adapter.azure` in `backends/factory-azure`

- [AzureModule](adapter/azure/AzureModule.md)
- [CosmosAccount](adapter/azure/CosmosAccount.md)
- [CosmosContexts](adapter/azure/CosmosContexts.md)
- [CosmosMemoryAutoConfiguration](adapter/azure/CosmosMemoryAutoConfiguration.md)
- [CosmosMemoryContainers](adapter/azure/CosmosMemoryContainers.md)
- [CosmosMemoryProperties](adapter/azure/CosmosMemoryProperties.md)
- [CosmosPropositions](adapter/azure/CosmosPropositions.md)
- [CosmosSnapshots](adapter/azure/CosmosSnapshots.md)

## Adapter: JDBC

`com.davidparry.factory.adapter.jdbc` in `backends/factory-jdbc`

- [JdbcContexts](adapter/jdbc/JdbcContexts.md)
- [JdbcImprovementStore](adapter/jdbc/JdbcImprovementStore.md)
- [JdbcMemoryAutoConfiguration](adapter/jdbc/JdbcMemoryAutoConfiguration.md)
- [JdbcModule](adapter/jdbc/JdbcModule.md)
- [JdbcPropositions](adapter/jdbc/JdbcPropositions.md)
- [JdbcSnapshotIndex](adapter/jdbc/JdbcSnapshotIndex.md)

## Adapter: Kafka

`com.davidparry.factory.adapter.kafka` in `backends/factory-kafka`

- [KafkaBackendProperties](adapter/kafka/KafkaBackendProperties.md)
- [KafkaBoardEvents](adapter/kafka/KafkaBoardEvents.md)
- [KafkaMessageQueue](adapter/kafka/KafkaMessageQueue.md)
- [KafkaMessageTopic](adapter/kafka/KafkaMessageTopic.md)
- [KafkaMessagingAutoConfiguration](adapter/kafka/KafkaMessagingAutoConfiguration.md)
- [KafkaModule](adapter/kafka/KafkaModule.md)
- [KafkaSender](adapter/kafka/KafkaSender.md)

## Adapter: ModelJars

`com.davidparry.factory.adapter.modeljars` in `backends/factory-modeljars`

- [ChatTemplates](adapter/modeljars/ChatTemplates.md)
- [ModelJarsAutoConfiguration](adapter/modeljars/ModelJarsAutoConfiguration.md)
- [ModelJarsCatalog](adapter/modeljars/ModelJarsCatalog.md)
- [ModelJarsChatModel](adapter/modeljars/ModelJarsChatModel.md)
- [ModelJarsChatOptions](adapter/modeljars/ModelJarsChatOptions.md)
- [ModelJarsDecisions](adapter/modeljars/ModelJarsDecisions.md)
- [ModelJarsFailures](adapter/modeljars/ModelJarsFailures.md)
- [ModelJarsModels](adapter/modeljars/ModelJarsModels.md)
- [ModelJarsModule](adapter/modeljars/ModelJarsModule.md)
- [ModelJarsProperties](adapter/modeljars/ModelJarsProperties.md)
- [ModelJarsScreenAutoConfiguration](adapter/modeljars/ModelJarsScreenAutoConfiguration.md)
- [ModelJarsScreenProperties](adapter/modeljars/ModelJarsScreenProperties.md)

## Adapter: MongoDB

`com.davidparry.factory.adapter.mongodb` in `backends/factory-mongodb`

- [MongoContexts](adapter/mongodb/MongoContexts.md)
- [MongoMemoryAutoConfiguration](adapter/mongodb/MongoMemoryAutoConfiguration.md)
- [MongoMemoryCollections](adapter/mongodb/MongoMemoryCollections.md)
- [MongoModule](adapter/mongodb/MongoModule.md)
- [MongoPropositions](adapter/mongodb/MongoPropositions.md)
- [MongoSnapshots](adapter/mongodb/MongoSnapshots.md)

## Adapter: Obsidian

`com.davidparry.factory.adapter.obsidian` in `backends/factory-obsidian`

- [ObsidianBackendProperties](adapter/obsidian/ObsidianBackendProperties.md)
- [ObsidianMemoryAutoConfiguration](adapter/obsidian/ObsidianMemoryAutoConfiguration.md)
- [ObsidianModule](adapter/obsidian/ObsidianModule.md)
- [ObsidianNotes](adapter/obsidian/ObsidianNotes.md)
- [ObsidianPropositions](adapter/obsidian/ObsidianPropositions.md)
- [ObsidianVault](adapter/obsidian/ObsidianVault.md)
- [ObsidianVaultCheck](adapter/obsidian/ObsidianVaultCheck.md)

## Adapter: Redis

`com.davidparry.factory.adapter.redis` in `backends/factory-redis`

- [RedisBackendProperties](adapter/redis/RedisBackendProperties.md)
- [RedisContexts](adapter/redis/RedisContexts.md)
- [RedisKeys](adapter/redis/RedisKeys.md)
- [RedisMemoryAutoConfiguration](adapter/redis/RedisMemoryAutoConfiguration.md)
- [RedisModule](adapter/redis/RedisModule.md)
- [RedisPersistenceCheck](adapter/redis/RedisPersistenceCheck.md)
- [RedisPropositions](adapter/redis/RedisPropositions.md)
- [RedisSnapshots](adapter/redis/RedisSnapshots.md)
- [RedisSpendStore](adapter/redis/RedisSpendStore.md)

## Adapter: YAML

`com.davidparry.factory.adapter.yaml` in `factory-core`

- [YamlBinding](adapter/yaml/YamlBinding.md)

## Backend selection

`com.davidparry.factory.backend` in `factory-core`

- [BackendAutoConfigurationFilter](backend/BackendAutoConfigurationFilter.md)
- [BackendCheck](backend/BackendCheck.md)
- [BackendChoice](backend/BackendChoice.md)
- [BackendComponent](backend/BackendComponent.md)
- [BackendInfoContributor](backend/BackendInfoContributor.md)
- [BackendNotPackagedException](backend/BackendNotPackagedException.md)
- [BackendNotPackagedFailureAnalyzer](backend/BackendNotPackagedFailureAnalyzer.md)
- [BackendSelection](backend/BackendSelection.md)
- [ConditionalOnBackend](backend/ConditionalOnBackend.md)
- [CoreModule](backend/CoreModule.md)
- [FactoryModule](backend/FactoryModule.md)
- [FactoryModules](backend/FactoryModules.md)
- [OnBackendCondition](backend/OnBackendCondition.md)

## Configuration

`com.davidparry.factory.config` in `factory-core`

- [BackendConfig](config/BackendConfig.md)
- [CloudConfig](config/CloudConfig.md)
- [CloudProperties](config/CloudProperties.md)
- [ContextProperties](config/ContextProperties.md)
- [GovernanceProperties](config/GovernanceProperties.md)
- [HitlConfig](config/HitlConfig.md)
- [HitlProperties](config/HitlProperties.md)
- [ImprovementConfig](config/ImprovementConfig.md)
- [ImprovementProperties](config/ImprovementProperties.md)
- [LlmConfig](config/LlmConfig.md)
- [LongTermConfig](config/LongTermConfig.md)
- [LongTermProperties](config/LongTermProperties.md)
- [MemoryConfig](config/MemoryConfig.md)
- [MemoryProperties](config/MemoryProperties.md)
- [ModelsProperties](config/ModelsProperties.md)
- [RunConfig](config/RunConfig.md)
- [RunProperties](config/RunProperties.md)

## Admin

`com.davidparry.factory.admin` in `factory-app`

- [AdminConfig](admin/AdminConfig.md)
- [AdminController](admin/AdminController.md)
- [AdminTokenFilter](admin/AdminTokenFilter.md)
- [ContextAdminController](admin/ContextAdminController.md)
- [GovernanceController](admin/GovernanceController.md)
- [HumanRequestController](admin/HumanRequestController.md)
- [MemoryViews](admin/MemoryViews.md)
- [PrometheusClient](admin/PrometheusClient.md)
- [PrometheusController](admin/PrometheusController.md)
- [PrometheusReadConfig](admin/PrometheusReadConfig.md)
- [RunController](admin/RunController.md)
- [RunTokenFilter](admin/RunTokenFilter.md)
- [ScreenOverrideController](admin/ScreenOverrideController.md)

## The request page's API

`com.davidparry.factory.hitl` in `factory-app`

- [HitlApiConfig](hitl/HitlApiConfig.md)
- [HitlController](hitl/HitlController.md)
- [HitlHeaders](hitl/HitlHeaders.md)

## Observability

`com.davidparry.factory.observability` in `factory-core`

- [AppMeters](observability/AppMeters.md)
- [FactoryMeters](observability/FactoryMeters.md)
- [MeteredNoticeListener](observability/MeteredNoticeListener.md)
- [MetricTagGuard](observability/MetricTagGuard.md)
- [ObservabilityConfig](observability/ObservabilityConfig.md)

## Test contracts

`com.davidparry.factory.contract` in `factory-test-contracts`

- [BoardEventsContract](contract/BoardEventsContract.md)
- [ContextRepositoryContract](contract/ContextRepositoryContract.md)
- [ContractNames](contract/ContractNames.md)
- [ImprovementStoreContract](contract/ImprovementStoreContract.md)
- [MessageQueueContract](contract/MessageQueueContract.md)
- [MessageTopicContract](contract/MessageTopicContract.md)
- [ModuleArchitecture](contract/ModuleArchitecture.md)
- [ObjectStoreContract](contract/ObjectStoreContract.md)
- [PropositionRepositoryContract](contract/PropositionRepositoryContract.md)
- [SecretReaderContract](contract/SecretReaderContract.md)
- [SnapshotStoreContract](contract/SnapshotStoreContract.md)
- [SpendStoreContract](contract/SpendStoreContract.md)
- [TestCodeArchitecture](contract/TestCodeArchitecture.md)
- [UnreachableBackendContract](contract/UnreachableBackendContract.md)

## Test support

`com.davidparry.factory.testsupport` in `factory-test-contracts`

- [TestImages](testsupport/TestImages.md)
- [TrustedCertificates](testsupport/TrustedCertificates.md)
- [WordEmbeddings](testsupport/WordEmbeddings.md)

## Agent packs

Prompt text owned by this repository.

- [design-components](agents/design-components.md)
- [design.risks](agents/design.risks.md)
- [design.task-plan](agents/design.task-plan.md)
- [design.technical](agents/design.technical.md)
- [improvement.draft](agents/improvement.draft.md)
- [improvement.review](agents/improvement.review.md)
- [improvement.triage](agents/improvement.triage.md)
- [readiness](agents/readiness.md)
- [traceability](agents/traceability.md)

## Configuration files

The Spring Boot settings: application.yml, the profiles beside it, what the tests and the E2E stacks add to them, and the model profiles.

- [application.yml](files/configuration/application-yml.md)
- [application-aws.yml](files/configuration/application-aws-yml.md)
- [application-cloudfoundry.yml](files/configuration/application-cloudfoundry-yml.md)
- [application-gcp.yml](files/configuration/application-gcp-yml.md)
- [application-jdbc.yml](files/configuration/application-jdbc-yml.md)
- [application-local.yml](files/configuration/application-local-yml.md)
- [application-obsidian.yml](files/configuration/application-obsidian-yml.md)
- [application-ollama-judge.yml](files/configuration/application-ollama-judge-yml.md)
- [application-redis.yml](files/configuration/application-redis-yml.md)
- [config/application.yml](files/configuration/config-application-yml.md)
- [application-e2e-aws.yml](files/configuration/application-e2e-aws-yml.md)
- [application-e2e-azure.yml](files/configuration/application-e2e-azure-yml.md)
- [application-e2e-mix.yml](files/configuration/application-e2e-mix-yml.md)
- [application-e2e-mongodb.yml](files/configuration/application-e2e-mongodb-yml.md)
- [application-e2e-obsidian.yml](files/configuration/application-e2e-obsidian-yml.md)
- [application-e2e-redis.yml](files/configuration/application-e2e-redis-yml.md)

## Database migrations

The Flyway migrations that build the Postgres schema the jdbc module keeps memory in.

- [V1__memory.sql](files/migrations/V1__memory-sql.md)
- [V2__embabel.sql](files/migrations/V2__embabel-sql.md)

## Behavior specs

The Cucumber features: the factory's behavior as Given, When and Then, run against the whole application with scripted models.

- [clarification-loop.feature](files/features/clarification-loop-feature.md)
- [context-budget.feature](files/features/context-budget-feature.md)
- [design-branch.feature](files/features/design-branch-feature.md)
- [guardrails.feature](files/features/guardrails-feature.md)
- [human-review.feature](files/features/human-review-feature.md)
- [input-screen.feature](files/features/input-screen-feature.md)
- [intake.feature](files/features/intake-feature.md)
- [memory-context.feature](files/features/memory-context-feature.md)
- [model-fallback.feature](files/features/model-fallback-feature.md)
- [observability.feature](files/features/observability-feature.md)
- [prompt-injection.feature](files/features/prompt-injection-feature.md)
- [readiness.feature](files/features/readiness-feature.md)
- [retries.feature](files/features/retries-feature.md)
- [skeleton.feature](files/features/skeleton-feature.md)

## Test suites

The E2E and live suites: the application against real backends, real models and the deployment stacks, each run by its own Maven profile or by every verify.

- [BackendBootIT](files/suites/BackendBootIT.md)
- [DesignAnthropicIT](files/suites/DesignAnthropicIT.md)
- [DesignFallbackOllamaIT](files/suites/DesignFallbackOllamaIT.md)
- [FactoryStackE2EIT](files/suites/FactoryStackE2EIT.md)
- [JdbcProfileIT](files/suites/JdbcProfileIT.md)
- [ModelProvidersE2EIT](files/suites/ModelProvidersE2EIT.md)
- [PackagedJarIT](files/suites/PackagedJarIT.md)
- [PromptCacheOllamaIT](files/suites/PromptCacheOllamaIT.md)
- [ReviewModelJarsIT](files/suites/ReviewModelJarsIT.md)
- [ReviewOllamaIT](files/suites/ReviewOllamaIT.md)
- [ScreenModelJarsIT](files/suites/ScreenModelJarsIT.md)
- [TokenizerModelJarsIT](files/suites/TokenizerModelJarsIT.md)

## Cloud Foundry

Deploying the factory to Cloud Foundry on GCP, Azure, or AWS, and running it on this machine the same way.

- [create-services.sh](files/cloudfoundry/create-services-sh.md)
- [deploy.sh](files/cloudfoundry/deploy-sh.md)
- [hitl/buildpack.yml](files/cloudfoundry/hitl-buildpack-yml.md)
- [hitl/manifest.yml](files/cloudfoundry/hitl-manifest-yml.md)
- [hitl/nginx.conf](files/cloudfoundry/hitl-nginx-conf.md)
- [hitl/page.conf](files/cloudfoundry/hitl-page-conf.md)
- [local/compose.yaml](files/cloudfoundry/local-compose-yaml.md)
- [local/hitl.conf](files/cloudfoundry/local-hitl-conf.md)
- [local/prometheus.yml](files/cloudfoundry/local-prometheus-yml.md)
- [local/run.sh](files/cloudfoundry/local-run-sh.md)
- [local/vcap-services.json](files/cloudfoundry/local-vcap-services-json.md)
- [manifest.yml](files/cloudfoundry/manifest-yml.md)
- [vars-production.yml](files/cloudfoundry/vars-production-yml.md)
- [vars-staging.yml](files/cloudfoundry/vars-staging-yml.md)

## Local services

Postgres, Redis, MongoDB and Kafka for trying the factory on this machine, outside the end-to-end suite.

- [compose.yaml](files/local/compose-yaml.md)
- [run.sh](files/local/run-sh.md)
- [try.sh](files/local/try-sh.md)

## Prometheus

The scrape configuration and the alert rules for the factory's meters, with the rules' own tests.

- [prometheus.yml](files/prometheus/prometheus-yml.md)
- [rules/guardrails.yml](files/prometheus/rules-guardrails-yml.md)
- [rules/guardrails.test.yml](files/prometheus/rules-guardrails-test-yml.md)

## Build and CI

The GitHub workflows, the local command that runs them, and the build tools factory-app runs on the sources as single-file Java programs.

- [ci.yml](files/build/ci-yml.md)
- [deploy.yml](files/build/deploy-yml.md)
- [live.yml](files/build/live-yml.md)
- [pages.yml](files/build/pages-yml.md)
- [ci.sh](files/build/ci-sh.md)
- [Chapters](files/build/Chapters.md)
- [CoverageGate](files/build/CoverageGate.md)
