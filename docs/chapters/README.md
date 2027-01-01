# Chapters

One chapter for every part of the project: each Maven module; each project type in [the component catalog](../component-catalog.md), with the contract suites and test support every backend's tests use; each agent pack; each configuration file, migration, behavior spec, deployment and monitoring file; each E2E and live suite; and the build. A library type has no chapter of its own: its explanation is repeated in every chapter whose type imports it. Each chapter ends with three training questions and their answers.

Every `mvn package` regenerates these pages from the code with [Chapters.java](../../factory-app/src/docs/Chapters.java). A chapter's prose is its source's own comment: a type's Javadoc, a POM's description, a file's header comment or a feature's description. So a correction belongs in the source, not here, and a project file that no chapter covers fails the build.

Modules: 17. Project types: 827. Agent packs: 24. Project files, suites and build tools: 97.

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
- [factory-git-mcp](modules/factory-git-mcp.md)
- [factory-client-mcp](modules/factory-client-mcp.md)
- [factory-spec-mcp](modules/factory-spec-mcp.md)

## Application

`com.davidparry.factory` in `factory-app`

- [FactoryApplication](FactoryApplication.md)

## Domain

`com.davidparry.factory.domain` in `factory-core`

- [package-info](domain/package-info.md)

## Domain: agents

`com.davidparry.factory.domain.agent` in `factory-core`

- [Agent](domain/agent/Agent.md)
- [AgentBinding](domain/agent/AgentBinding.md)
- [AgentCatalog](domain/agent/AgentCatalog.md)
- [AgentContract](domain/agent/AgentContract.md)
- [AgentId](domain/agent/AgentId.md)
- [AgentObserver](domain/agent/AgentObserver.md)
- [AgentOptions](domain/agent/AgentOptions.md)
- [AgentPack](domain/agent/AgentPack.md)
- [AgentSession](domain/agent/AgentSession.md)
- [AgentSpec](domain/agent/AgentSpec.md)
- [AskCondition](domain/agent/AskCondition.md)
- [AskKind](domain/agent/AskKind.md)
- [AskRule](domain/agent/AskRule.md)
- [AttemptContext](domain/agent/AttemptContext.md)
- [AttemptListener](domain/agent/AttemptListener.md)
- [AttemptReport](domain/agent/AttemptReport.md)
- [BoardCandidates](domain/agent/BoardCandidates.md)
- [CandidateOffer](domain/agent/CandidateOffer.md)
- [CandidateSource](domain/agent/CandidateSource.md)
- [CandidateTraits](domain/agent/CandidateTraits.md)
- [CheckId](domain/agent/CheckId.md)
- [CompiledProfile](domain/agent/CompiledProfile.md)
- [ContextCandidate](domain/agent/ContextCandidate.md)
- [ContextPlan](domain/agent/ContextPlan.md)
- [ContextPlanner](domain/agent/ContextPlanner.md)
- [ContextRequest](domain/agent/ContextRequest.md)
- [ContextSelection](domain/agent/ContextSelection.md)
- [EligibilityPolicy](domain/agent/EligibilityPolicy.md)
- [EpisodesReference](domain/agent/EpisodesReference.md)
- [FactCandidates](domain/agent/FactCandidates.md)
- [FailureClassifier](domain/agent/FailureClassifier.md)
- [HumanOutcome](domain/agent/HumanOutcome.md)
- [HumanPage](domain/agent/HumanPage.md)
- [HumanRulebook](domain/agent/HumanRulebook.md)
- [HumanRules](domain/agent/HumanRules.md)
- [LlmOptions](domain/agent/LlmOptions.md)
- [LongTermCandidates](domain/agent/LongTermCandidates.md)
- [ManifestPolicy](domain/agent/ManifestPolicy.md)
- [MemoryComposer](domain/agent/MemoryComposer.md)
- [MemoryPack](domain/agent/MemoryPack.md)
- [MemoryPackManifest](domain/agent/MemoryPackManifest.md)
- [MemoryQuery](domain/agent/MemoryQuery.md)
- [MemoryRollout](domain/agent/MemoryRollout.md)
- [MemorySelectionRequest](domain/agent/MemorySelectionRequest.md)
- [MemorySelector](domain/agent/MemorySelector.md)
- [ModelRole](domain/agent/ModelRole.md)
- [OfferedCandidate](domain/agent/OfferedCandidate.md)
- [OmissionReason](domain/agent/OmissionReason.md)
- [OutputCheck](domain/agent/OutputCheck.md)
- [OutputGuard](domain/agent/OutputGuard.md)
- [PageValues](domain/agent/PageValues.md)
- [ProfileCompiler](domain/agent/ProfileCompiler.md)
- [ProfileRule](domain/agent/ProfileRule.md)
- [ProfileSource](domain/agent/ProfileSource.md)
- [ReasonCode](domain/agent/ReasonCode.md)
- [RetryNotes](domain/agent/RetryNotes.md)
- [RetryPolicy](domain/agent/RetryPolicy.md)
- [RuleKind](domain/agent/RuleKind.md)
- [RunBudget](domain/agent/RunBudget.md)
- [Skill](domain/agent/Skill.md)
- [SkillId](domain/agent/SkillId.md)
- [Sleeper](domain/agent/Sleeper.md)
- [StepAttempt](domain/agent/StepAttempt.md)
- [StepFailure](domain/agent/StepFailure.md)
- [StepFailureException](domain/agent/StepFailureException.md)
- [StepHistory](domain/agent/StepHistory.md)
- [StepKey](domain/agent/StepKey.md)
- [StepOptions](domain/agent/StepOptions.md)
- [StepOutcome](domain/agent/StepOutcome.md)
- [StepRunner](domain/agent/StepRunner.md)
- [SystemPrompts](domain/agent/SystemPrompts.md)
- [ToolContract](domain/agent/ToolContract.md)
- [ToolId](domain/agent/ToolId.md)
- [TryLimit](domain/agent/TryLimit.md)
- [package-info](domain/agent/package-info.md)

## Domain: runs

`com.davidparry.factory.domain.run` in `factory-core`

- [ApplicationLocator](domain/run/ApplicationLocator.md)
- [ApprovalResumeJobs](domain/run/ApprovalResumeJobs.md)
- [BoardMemoryJobs](domain/run/BoardMemoryJobs.md)
- [ContextRunMemory](domain/run/ContextRunMemory.md)
- [CopyPolicy](domain/run/CopyPolicy.md)
- [HumanDecision](domain/run/HumanDecision.md)
- [HumanDelivery](domain/run/HumanDelivery.md)
- [HumanDesk](domain/run/HumanDesk.md)
- [HumanGate](domain/run/HumanGate.md)
- [HumanLink](domain/run/HumanLink.md)
- [HumanLinks](domain/run/HumanLinks.md)
- [HumanNotice](domain/run/HumanNotice.md)
- [HumanNotifier](domain/run/HumanNotifier.md)
- [HumanRequest](domain/run/HumanRequest.md)
- [HumanRequestStatus](domain/run/HumanRequestStatus.md)
- [IntakeInbox](domain/run/IntakeInbox.md)
- [IntakeMessage](domain/run/IntakeMessage.md)
- [IntakePump](domain/run/IntakePump.md)
- [KillSwitch](domain/run/KillSwitch.md)
- [LeasedRunDriver](domain/run/LeasedRunDriver.md)
- [LinkTarget](domain/run/LinkTarget.md)
- [LongTermRunMemory](domain/run/LongTermRunMemory.md)
- [MemoryJob](domain/run/MemoryJob.md)
- [MemoryJobDone](domain/run/MemoryJobDone.md)
- [MemoryJobs](domain/run/MemoryJobs.md)
- [PassLocks](domain/run/PassLocks.md)
- [PromptScreen](domain/run/PromptScreen.md)
- [PublicationPolicy](domain/run/PublicationPolicy.md)
- [RecordedAttempt](domain/run/RecordedAttempt.md)
- [RequestTokens](domain/run/RequestTokens.md)
- [RiskTier](domain/run/RiskTier.md)
- [RunArchive](domain/run/RunArchive.md)
- [RunBoard](domain/run/RunBoard.md)
- [RunDriver](domain/run/RunDriver.md)
- [RunGovernance](domain/run/RunGovernance.md)
- [RunIntake](domain/run/RunIntake.md)
- [RunLimits](domain/run/RunLimits.md)
- [RunMemory](domain/run/RunMemory.md)
- [RunNotice](domain/run/RunNotice.md)
- [RunObserver](domain/run/RunObserver.md)
- [RunRequest](domain/run/RunRequest.md)
- [RunResult](domain/run/RunResult.md)
- [RunState](domain/run/RunState.md)
- [RunStatus](domain/run/RunStatus.md)
- [ScreenAllowance](domain/run/ScreenAllowance.md)
- [ScreenDecision](domain/run/ScreenDecision.md)
- [ScreenListener](domain/run/ScreenListener.md)
- [ScreenModel](domain/run/ScreenModel.md)
- [ScreenOverride](domain/run/ScreenOverride.md)
- [ScreenQuestion](domain/run/ScreenQuestion.md)
- [SecretSource](domain/run/SecretSource.md)
- [SeenDeliveries](domain/run/SeenDeliveries.md)
- [SessionIndex](domain/run/SessionIndex.md)
- [StatusNotice](domain/run/StatusNotice.md)
- [UnownedStart](domain/run/UnownedStart.md)
- [package-info](domain/run/package-info.md)

## Domain: design

`com.davidparry.factory.domain.design` in `factory-core`

- [ApplicationRead](domain/design/ApplicationRead.md)
- [ApplicationReader](domain/design/ApplicationReader.md)
- [ApplicationSurvey](domain/design/ApplicationSurvey.md)
- [ComponentBrief](domain/design/ComponentBrief.md)
- [ComponentDraft](domain/design/ComponentDraft.md)
- [DesignGuard](domain/design/DesignGuard.md)
- [DesignOutputs](domain/design/DesignOutputs.md)
- [DesignReview](domain/design/DesignReview.md)
- [DesignReviewBrief](domain/design/DesignReviewBrief.md)
- [DesignReviewGuard](domain/design/DesignReviewGuard.md)
- [DesignTables](domain/design/DesignTables.md)
- [RequirementsAndDraft](domain/design/RequirementsAndDraft.md)
- [RiskGuard](domain/design/RiskGuard.md)
- [RiskList](domain/design/RiskList.md)
- [TaskPlan](domain/design/TaskPlan.md)
- [TaskPlanBrief](domain/design/TaskPlanBrief.md)
- [TaskPlanGuard](domain/design/TaskPlanGuard.md)
- [TechnicalDesign](domain/design/TechnicalDesign.md)
- [TechnicalDesignGuard](domain/design/TechnicalDesignGuard.md)
- [TraceabilityGuard](domain/design/TraceabilityGuard.md)
- [TraceabilityReport](domain/design/TraceabilityReport.md)
- [package-info](domain/design/package-info.md)

## Domain: testing

`com.davidparry.factory.domain.testing` in `factory-core`

- [ArchitectureReview](domain/testing/ArchitectureReview.md)
- [ArchitectureReviewGuard](domain/testing/ArchitectureReviewGuard.md)
- [ProjectFacts](domain/testing/ProjectFacts.md)
- [ProjectSessions](domain/testing/ProjectSessions.md)
- [RedCheck](domain/testing/RedCheck.md)
- [RedFailureReview](domain/testing/RedFailureReview.md)
- [RedTests](domain/testing/RedTests.md)
- [RedTestsGuard](domain/testing/RedTestsGuard.md)
- [ReviewBrief](domain/testing/ReviewBrief.md)
- [ScenarioDraft](domain/testing/ScenarioDraft.md)
- [ScenarioGuard](domain/testing/ScenarioGuard.md)
- [SpecRequirement](domain/testing/SpecRequirement.md)
- [TestRun](domain/testing/TestRun.md)
- [TestSetupGuard](domain/testing/TestSetupGuard.md)
- [TestSetupPlan](domain/testing/TestSetupPlan.md)
- [TestTargets](domain/testing/TestTargets.md)
- [TestingBrief](domain/testing/TestingBrief.md)
- [package-info](domain/testing/package-info.md)

## Domain: delivery

`com.davidparry.factory.domain.delivery` in `factory-core`

- [DeliveryBrief](domain/delivery/DeliveryBrief.md)
- [DeliveryBuild](domain/delivery/DeliveryBuild.md)
- [DeliveryChecks](domain/delivery/DeliveryChecks.md)
- [DeliveryEvidence](domain/delivery/DeliveryEvidence.md)
- [DeliveryReview](domain/delivery/DeliveryReview.md)
- [DevelopmentDraft](domain/delivery/DevelopmentDraft.md)
- [RequirementRevision](domain/delivery/RequirementRevision.md)
- [package-info](domain/delivery/package-info.md)

## Domain: assurance

`com.davidparry.factory.domain.assurance` in `factory-core`

- [Assessed](domain/assurance/Assessed.md)
- [Assessment](domain/assurance/Assessment.md)
- [Assured](domain/assurance/Assured.md)
- [JudgeBrief](domain/assurance/JudgeBrief.md)
- [Judged](domain/assurance/Judged.md)
- [OptionBrief](domain/assurance/OptionBrief.md)
- [OptionScore](domain/assurance/OptionScore.md)
- [OptionScores](domain/assurance/OptionScores.md)
- [Rubric](domain/assurance/Rubric.md)
- [SecurityBrief](domain/assurance/SecurityBrief.md)
- [SecurityEvidence](domain/assurance/SecurityEvidence.md)
- [SecurityFinding](domain/assurance/SecurityFinding.md)
- [SecurityProposal](domain/assurance/SecurityProposal.md)
- [SecurityRating](domain/assurance/SecurityRating.md)
- [SecurityReport](domain/assurance/SecurityReport.md)
- [SecurityReview](domain/assurance/SecurityReview.md)
- [SecurityReviewPolicy](domain/assurance/SecurityReviewPolicy.md)
- [SecurityScanner](domain/assurance/SecurityScanner.md)
- [Selection](domain/assurance/Selection.md)
- [Severity](domain/assurance/Severity.md)
- [Texts](domain/assurance/Texts.md)
- [Violation](domain/assurance/Violation.md)
- [package-info](domain/assurance/package-info.md)

## Domain: routes

`com.davidparry.factory.domain.route` in `factory-core`

- [RouteRules](domain/route/RouteRules.md)
- [RouteSteps](domain/route/RouteSteps.md)
- [package-info](domain/route/package-info.md)

## Domain: readiness

`com.davidparry.factory.domain.readiness` in `factory-core`

- [ArchitectureArea](domain/readiness/ArchitectureArea.md)
- [ArchitectureBrief](domain/readiness/ArchitectureBrief.md)
- [ArchitectureBriefGuard](domain/readiness/ArchitectureBriefGuard.md)
- [ArchitectureLayout](domain/readiness/ArchitectureLayout.md)
- [ArchitectureRecord](domain/readiness/ArchitectureRecord.md)
- [ArchitectureSurvey](domain/readiness/ArchitectureSurvey.md)
- [AreaBrief](domain/readiness/AreaBrief.md)
- [CatalogDraft](domain/readiness/CatalogDraft.md)
- [CatalogGuard](domain/readiness/CatalogGuard.md)
- [CatalogSessions](domain/readiness/CatalogSessions.md)
- [CriteriaConflicts](domain/readiness/CriteriaConflicts.md)
- [DecisionProposer](domain/readiness/DecisionProposer.md)
- [DeliverySessions](domain/readiness/DeliverySessions.md)
- [DesignQuestions](domain/readiness/DesignQuestions.md)
- [GoldenCase](domain/readiness/GoldenCase.md)
- [OpenQuestions](domain/readiness/OpenQuestions.md)
- [ProjectCatalog](domain/readiness/ProjectCatalog.md)
- [ReadinessGuard](domain/readiness/ReadinessGuard.md)
- [ReadinessStatus](domain/readiness/ReadinessStatus.md)
- [ReadinessVerdict](domain/readiness/ReadinessVerdict.md)
- [RepositoryUrls](domain/readiness/RepositoryUrls.md)
- [RequirementsCatalog](domain/readiness/RequirementsCatalog.md)
- [RequirementsDocument](domain/readiness/RequirementsDocument.md)
- [RequirementsOutcome](domain/readiness/RequirementsOutcome.md)
- [RequirementsProposer](domain/readiness/RequirementsProposer.md)
- [SessionRepositories](domain/readiness/SessionRepositories.md)
- [SourceFile](domain/readiness/SourceFile.md)
- [SpecCheckpoint](domain/readiness/SpecCheckpoint.md)
- [SpecDocument](domain/readiness/SpecDocument.md)
- [package-info](domain/readiness/package-info.md)

## Domain: board

`com.davidparry.factory.domain.memory` in `factory-core`

- [BoardCompactor](domain/memory/BoardCompactor.md)
- [BoardFence](domain/memory/BoardFence.md)
- [BoardView](domain/memory/BoardView.md)
- [CompactSettings](domain/memory/CompactSettings.md)
- [Compactor](domain/memory/Compactor.md)
- [ContextEdit](domain/memory/ContextEdit.md)
- [ContextEntry](domain/memory/ContextEntry.md)
- [ContextId](domain/memory/ContextId.md)
- [ContextLineage](domain/memory/ContextLineage.md)
- [ContextLocks](domain/memory/ContextLocks.md)
- [ContextRepository](domain/memory/ContextRepository.md)
- [EntryRef](domain/memory/EntryRef.md)
- [MemoryCodec](domain/memory/MemoryCodec.md)
- [MemoryConflictException](domain/memory/MemoryConflictException.md)
- [MemoryContext](domain/memory/MemoryContext.md)
- [MemoryEntry](domain/memory/MemoryEntry.md)
- [MemoryId](domain/memory/MemoryId.md)
- [MemoryListener](domain/memory/MemoryListener.md)
- [MemoryRead](domain/memory/MemoryRead.md)
- [MemoryScope](domain/memory/MemoryScope.md)
- [MemoryStore](domain/memory/MemoryStore.md)
- [NewEntry](domain/memory/NewEntry.md)
- [Producer](domain/memory/Producer.md)
- [ProtectedSlices](domain/memory/ProtectedSlices.md)
- [Questions](domain/memory/Questions.md)
- [ReadMode](domain/memory/ReadMode.md)
- [ReadOrder](domain/memory/ReadOrder.md)
- [ReadPriority](domain/memory/ReadPriority.md)
- [RequirementIds](domain/memory/RequirementIds.md)
- [SessionProjection](domain/memory/SessionProjection.md)
- [SessionProjector](domain/memory/SessionProjector.md)
- [SessionReducer](domain/memory/SessionReducer.md)
- [SessionView](domain/memory/SessionView.md)
- [TextDigest](domain/memory/TextDigest.md)
- [WorkId](domain/memory/WorkId.md)
- [package-info](domain/memory/package-info.md)

## Domain: models

`com.davidparry.factory.domain.model` in `factory-core`

- [ContextBudget](domain/model/ContextBudget.md)
- [ModelProfile](domain/model/ModelProfile.md)
- [PromptCache](domain/model/PromptCache.md)
- [PromptUsage](domain/model/PromptUsage.md)
- [Thinking](domain/model/Thinking.md)
- [TokenEstimator](domain/model/TokenEstimator.md)
- [package-info](domain/model/package-info.md)

## Domain: long-term memory

`com.davidparry.factory.domain.longterm` in `factory-core`

- [Admission](domain/longterm/Admission.md)
- [AdmissionPolicy](domain/longterm/AdmissionPolicy.md)
- [AnswerProposer](domain/longterm/AnswerProposer.md)
- [Authority](domain/longterm/Authority.md)
- [ConsolidationPass](domain/longterm/ConsolidationPass.md)
- [Consolidator](domain/longterm/Consolidator.md)
- [FactAdmissionPolicy](domain/longterm/FactAdmissionPolicy.md)
- [FactKey](domain/longterm/FactKey.md)
- [GateAdmissionPolicy](domain/longterm/GateAdmissionPolicy.md)
- [KnowledgeType](domain/longterm/KnowledgeType.md)
- [LongTermMemory](domain/longterm/LongTermMemory.md)
- [LongTermReference](domain/longterm/LongTermReference.md)
- [LongTermSettings](domain/longterm/LongTermSettings.md)
- [MemoryAdmissionService](domain/longterm/MemoryAdmissionService.md)
- [Proposer](domain/longterm/Proposer.md)
- [Proposition](domain/longterm/Proposition.md)
- [PropositionQuery](domain/longterm/PropositionQuery.md)
- [PropositionRepository](domain/longterm/PropositionRepository.md)
- [PropositionStatus](domain/longterm/PropositionStatus.md)
- [SourceRef](domain/longterm/SourceRef.md)
- [TopicViewBuilder](domain/longterm/TopicViewBuilder.md)
- [Validity](domain/longterm/Validity.md)
- [package-info](domain/longterm/package-info.md)

## Domain: improvement

`com.davidparry.factory.domain.improvement` in `factory-core`

- [ChangeKind](domain/improvement/ChangeKind.md)
- [FileEdit](domain/improvement/FileEdit.md)
- [Finding](domain/improvement/Finding.md)
- [FindingCandidates](domain/improvement/FindingCandidates.md)
- [FindingStore](domain/improvement/FindingStore.md)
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

## Domain: episodes

`com.davidparry.factory.domain.episodic` in `factory-core`

- [Episode](domain/episodic/Episode.md)
- [EpisodeCandidates](domain/episodic/EpisodeCandidates.md)
- [EpisodeOutcome](domain/episodic/EpisodeOutcome.md)
- [EpisodeQuery](domain/episodic/EpisodeQuery.md)
- [EpisodeRecorder](domain/episodic/EpisodeRecorder.md)
- [EpisodeRepository](domain/episodic/EpisodeRepository.md)
- [RepresentativeSelector](domain/episodic/RepresentativeSelector.md)
- [package-info](domain/episodic/package-info.md)

## Adapter: agents and Spring AI

`com.davidparry.factory.adapter.agent` in `factory-core`

- [AgentComposer](adapter/agent/AgentComposer.md)
- [AgentDirectory](adapter/agent/AgentDirectory.md)
- [AgentMemorySelector](adapter/agent/AgentMemorySelector.md)
- [AgentRequests](adapter/agent/AgentRequests.md)
- [AgentRuntime](adapter/agent/AgentRuntime.md)
- [ArchitectureTools](adapter/agent/ArchitectureTools.md)
- [AutomaticToolCallback](adapter/agent/AutomaticToolCallback.md)
- [BoardTools](adapter/agent/BoardTools.md)
- [BoardWriter](adapter/agent/BoardWriter.md)
- [CallGuardAdvisor](adapter/agent/CallGuardAdvisor.md)
- [CallTrace](adapter/agent/CallTrace.md)
- [CanarySettings](adapter/agent/CanarySettings.md)
- [CanarySignals](adapter/agent/CanarySignals.md)
- [CappedToolCallback](adapter/agent/CappedToolCallback.md)
- [CheckoutCatalog](adapter/agent/CheckoutCatalog.md)
- [CheckoutDeliveryWork](adapter/agent/CheckoutDeliveryWork.md)
- [CheckoutDiscovery](adapter/agent/CheckoutDiscovery.md)
- [CheckoutJournal](adapter/agent/CheckoutJournal.md)
- [CheckoutPassBarrier](adapter/agent/CheckoutPassBarrier.md)
- [CheckoutSecurity](adapter/agent/CheckoutSecurity.md)
- [CheckoutSessions](adapter/agent/CheckoutSessions.md)
- [CheckoutTesting](adapter/agent/CheckoutTesting.md)
- [ClasspathAgentPackLoader](adapter/agent/ClasspathAgentPackLoader.md)
- [ClasspathProfileLoader](adapter/agent/ClasspathProfileLoader.md)
- [CompactToolCallback](adapter/agent/CompactToolCallback.md)
- [ComputedAgent](adapter/agent/ComputedAgent.md)
- [ContextSettings](adapter/agent/ContextSettings.md)
- [CountedToolCallback](adapter/agent/CountedToolCallback.md)
- [DefaultAgentCatalog](adapter/agent/DefaultAgentCatalog.md)
- [DeliveryCheckout](adapter/agent/DeliveryCheckout.md)
- [FactoryMcpMetaConverter](adapter/agent/FactoryMcpMetaConverter.md)
- [FrontMatter](adapter/agent/FrontMatter.md)
- [GoldenSet](adapter/agent/GoldenSet.md)
- [HumanBlock](adapter/agent/HumanBlock.md)
- [MappingToolBinder](adapter/agent/MappingToolBinder.md)
- [McpCallLedger](adapter/agent/McpCallLedger.md)
- [McpCallOutcome](adapter/agent/McpCallOutcome.md)
- [McpServers](adapter/agent/McpServers.md)
- [MemorySearchTools](adapter/agent/MemorySearchTools.md)
- [ModelCandidate](adapter/agent/ModelCandidate.md)
- [ModelFailover](adapter/agent/ModelFailover.md)
- [NamedTool](adapter/agent/NamedTool.md)
- [OutputGate](adapter/agent/OutputGate.md)
- [OutputValidator](adapter/agent/OutputValidator.md)
- [PackAgent](adapter/agent/PackAgent.md)
- [PackAgentFactory](adapter/agent/PackAgentFactory.md)
- [PrefixedToolCallback](adapter/agent/PrefixedToolCallback.md)
- [PromptTokens](adapter/agent/PromptTokens.md)
- [ReadinessCanary](adapter/agent/ReadinessCanary.md)
- [ReplyParser](adapter/agent/ReplyParser.md)
- [ScreenedToolCallback](adapter/agent/ScreenedToolCallback.md)
- [SpecJar](adapter/agent/SpecJar.md)
- [SpecMcpTools](adapter/agent/SpecMcpTools.md)
- [SpecSessions](adapter/agent/SpecSessions.md)
- [SpecTools](adapter/agent/SpecTools.md)
- [StdioSpecClient](adapter/agent/StdioSpecClient.md)
- [ThreadSleeper](adapter/agent/ThreadSleeper.md)
- [ToolBinder](adapter/agent/ToolBinder.md)
- [ToolCallLedger](adapter/agent/ToolCallLedger.md)
- [ToolContractAdvisor](adapter/agent/ToolContractAdvisor.md)
- [TracedMcpToolCallback](adapter/agent/TracedMcpToolCallback.md)

## Adapter: assurance

`com.davidparry.factory.adapter.assurance` in `factory-core`

- [Assurance](adapter/assurance/Assurance.md)
- [AssuranceBoard](adapter/assurance/AssuranceBoard.md)
- [AssuranceListener](adapter/assurance/AssuranceListener.md)
- [AssuredImprovement](adapter/assurance/AssuredImprovement.md)
- [ConfinedSecurityScanner](adapter/assurance/ConfinedSecurityScanner.md)
- [JudgeGate](adapter/assurance/JudgeGate.md)
- [Lessons](adapter/assurance/Lessons.md)
- [RubricCatalog](adapter/assurance/RubricCatalog.md)

## Adapter: Spring AI Agent graphs

`com.davidparry.factory.adapter.graph` in `factory-core`

- [AssuranceSteps](adapter/graph/AssuranceSteps.md)
- [AssuredRoute](adapter/graph/AssuredRoute.md)
- [BoardCheckpointStore](adapter/graph/BoardCheckpointStore.md)
- [CatalogSteps](adapter/graph/CatalogSteps.md)
- [DeliveryRoute](adapter/graph/DeliveryRoute.md)
- [DeliverySteps](adapter/graph/DeliverySteps.md)
- [DesignReviewStep](adapter/graph/DesignReviewStep.md)
- [EmptyReplyAdvisor](adapter/graph/EmptyReplyAdvisor.md)
- [FactoryGraph](adapter/graph/FactoryGraph.md)
- [FactoryRoute](adapter/graph/FactoryRoute.md)
- [GraphImprovementWorkflow](adapter/graph/GraphImprovementWorkflow.md)
- [GraphRunDriver](adapter/graph/GraphRunDriver.md)
- [HumanReply](adapter/graph/HumanReply.md)
- [ImprovementPrompts](adapter/graph/ImprovementPrompts.md)
- [ImprovementReplay](adapter/graph/ImprovementReplay.md)
- [NodeCheck](adapter/graph/NodeCheck.md)
- [OptionNames](adapter/graph/OptionNames.md)
- [PassInterceptors](adapter/graph/PassInterceptors.md)
- [RunLifecycleHook](adapter/graph/RunLifecycleHook.md)
- [RunPass](adapter/graph/RunPass.md)
- [RunStop](adapter/graph/RunStop.md)
- [ScreenHook](adapter/graph/ScreenHook.md)
- [SurveySteps](adapter/graph/SurveySteps.md)
- [TestingSteps](adapter/graph/TestingSteps.md)
- [WorkflowView](adapter/graph/WorkflowView.md)

## Adapter: accepted requirements

`com.davidparry.factory.adapter.readiness` in `factory-core`

- [ApplicationSources](adapter/readiness/ApplicationSources.md)
- [ArchitectureFiles](adapter/readiness/ArchitectureFiles.md)
- [ArchitectureMemory](adapter/readiness/ArchitectureMemory.md)
- [ArchitectureSurveys](adapter/readiness/ArchitectureSurveys.md)
- [ClientCalls](adapter/readiness/ClientCalls.md)
- [FolderRequirements](adapter/readiness/FolderRequirements.md)
- [GitCalls](adapter/readiness/GitCalls.md)
- [McpCalls](adapter/readiness/McpCalls.md)
- [ProjectCalls](adapter/readiness/ProjectCalls.md)
- [ProjectMemory](adapter/readiness/ProjectMemory.md)
- [SpecCalls](adapter/readiness/SpecCalls.md)
- [SpecMemory](adapter/readiness/SpecMemory.md)

## Adapter: improvement

`com.davidparry.factory.adapter.improvement` in `factory-core`

- [GitHubChangePublisher](adapter/improvement/GitHubChangePublisher.md)
- [HttpGitHubClient](adapter/improvement/HttpGitHubClient.md)
- [ImprovementRunObserver](adapter/improvement/ImprovementRunObserver.md)
- [ImprovementSignal](adapter/improvement/ImprovementSignal.md)
- [ImprovementWorker](adapter/improvement/ImprovementWorker.md)
- [InMemoryImprovementStore](adapter/improvement/InMemoryImprovementStore.md)
- [LocalChangeBackfill](adapter/improvement/LocalChangeBackfill.md)
- [LocalChangeBranch](adapter/improvement/LocalChangeBranch.md)
- [LocalChanges](adapter/improvement/LocalChanges.md)
- [Replay](adapter/improvement/Replay.md)
- [ReplayTexts](adapter/improvement/ReplayTexts.md)

## Adapter: asking a person

`com.davidparry.factory.adapter.human` in `factory-core`

- [AnswerForm](adapter/human/AnswerForm.md)
- [AnswerProblem](adapter/human/AnswerProblem.md)
- [AnswerReader](adapter/human/AnswerReader.md)
- [ApprovalResumeCoordinator](adapter/human/ApprovalResumeCoordinator.md)
- [EmailInbox](adapter/human/EmailInbox.md)
- [EntraTokens](adapter/human/EntraTokens.md)
- [HttpSend](adapter/human/HttpSend.md)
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

## Adapter: models and budgets

`com.davidparry.factory.adapter.llm` in `factory-core`

- [AgentCostBudget](adapter/llm/AgentCostBudget.md)
- [AnthropicLimitsSource](adapter/llm/AnthropicLimitsSource.md)
- [AnthropicSupport](adapter/llm/AnthropicSupport.md)
- [CalibratedTokenEstimator](adapter/llm/CalibratedTokenEstimator.md)
- [CallEstimate](adapter/llm/CallEstimate.md)
- [ChatModelRegistry](adapter/llm/ChatModelRegistry.md)
- [CostBudget](adapter/llm/CostBudget.md)
- [CostGuard](adapter/llm/CostGuard.md)
- [DiscoveredLimits](adapter/llm/DiscoveredLimits.md)
- [FinishReasons](adapter/llm/FinishReasons.md)
- [GuardedChatClientFactory](adapter/llm/GuardedChatClientFactory.md)
- [InMemoryTokenLedger](adapter/llm/InMemoryTokenLedger.md)
- [JTokkitTokenEstimator](adapter/llm/JTokkitTokenEstimator.md)
- [ModelGate](adapter/llm/ModelGate.md)
- [ModelHealth](adapter/llm/ModelHealth.md)
- [ModelLimitsException](adapter/llm/ModelLimitsException.md)
- [ModelLimitsHealthIndicator](adapter/llm/ModelLimitsHealthIndicator.md)
- [ModelLimitsListener](adapter/llm/ModelLimitsListener.md)
- [ModelLimitsSource](adapter/llm/ModelLimitsSource.md)
- [ModelLimitsVerifier](adapter/llm/ModelLimitsVerifier.md)
- [ModelProfileOverride](adapter/llm/ModelProfileOverride.md)
- [ModelProfiles](adapter/llm/ModelProfiles.md)
- [ModelProvider](adapter/llm/ModelProvider.md)
- [ModelRoleCatalog](adapter/llm/ModelRoleCatalog.md)
- [ModelRouter](adapter/llm/ModelRouter.md)
- [ModelSettings](adapter/llm/ModelSettings.md)
- [OllamaLimitsSource](adapter/llm/OllamaLimitsSource.md)
- [OllamaNoTruncation](adapter/llm/OllamaNoTruncation.md)
- [OllamaSupport](adapter/llm/OllamaSupport.md)
- [OpenAiSupport](adapter/llm/OpenAiSupport.md)
- [ProviderFailureClassifier](adapter/llm/ProviderFailureClassifier.md)
- [ProviderSupport](adapter/llm/ProviderSupport.md)
- [Providers](adapter/llm/Providers.md)
- [ResolvedModel](adapter/llm/ResolvedModel.md)
- [RoutingSettings](adapter/llm/RoutingSettings.md)
- [RoutingStrategy](adapter/llm/RoutingStrategy.md)
- [SpendStore](adapter/llm/SpendStore.md)
- [SpendWindow](adapter/llm/SpendWindow.md)
- [StoreTokenLedger](adapter/llm/StoreTokenLedger.md)
- [TokenBudget](adapter/llm/TokenBudget.md)
- [TokenEstimators](adapter/llm/TokenEstimators.md)
- [TokenLedger](adapter/llm/TokenLedger.md)

## Adapter: board storage

`com.davidparry.factory.adapter.memory` in `factory-core`

- [BoardPassLocks](adapter/memory/BoardPassLocks.md)
- [InMemoryContextLocks](adapter/memory/InMemoryContextLocks.md)
- [InMemoryContextRepository](adapter/memory/InMemoryContextRepository.md)
- [InMemoryEpisodeRepository](adapter/memory/InMemoryEpisodeRepository.md)
- [InMemoryMemoryStore](adapter/memory/InMemoryMemoryStore.md)
- [InMemoryPropositionRepository](adapter/memory/InMemoryPropositionRepository.md)
- [JsonMemoryCodec](adapter/memory/JsonMemoryCodec.md)
- [LeaseContextLocks](adapter/memory/LeaseContextLocks.md)
- [MemoryDocuments](adapter/memory/MemoryDocuments.md)
- [MemoryJobWorker](adapter/memory/MemoryJobWorker.md)
- [ObservedMemoryStore](adapter/memory/ObservedMemoryStore.md)
- [ObservedMemoryStorePostProcessor](adapter/memory/ObservedMemoryStorePostProcessor.md)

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
- [DynamoContextRepository](adapter/aws/DynamoContextRepository.md)
- [DynamoEpisodeRepository](adapter/aws/DynamoEpisodeRepository.md)
- [DynamoItems](adapter/aws/DynamoItems.md)
- [DynamoLeases](adapter/aws/DynamoLeases.md)
- [DynamoMemoryAutoConfiguration](adapter/aws/DynamoMemoryAutoConfiguration.md)
- [DynamoMemoryProperties](adapter/aws/DynamoMemoryProperties.md)
- [DynamoMemoryStore](adapter/aws/DynamoMemoryStore.md)
- [DynamoMemoryTables](adapter/aws/DynamoMemoryTables.md)
- [DynamoPropositionRepository](adapter/aws/DynamoPropositionRepository.md)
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
- [CosmosContextRepository](adapter/azure/CosmosContextRepository.md)
- [CosmosEpisodeRepository](adapter/azure/CosmosEpisodeRepository.md)
- [CosmosLeases](adapter/azure/CosmosLeases.md)
- [CosmosMemoryAutoConfiguration](adapter/azure/CosmosMemoryAutoConfiguration.md)
- [CosmosMemoryContainers](adapter/azure/CosmosMemoryContainers.md)
- [CosmosMemoryProperties](adapter/azure/CosmosMemoryProperties.md)
- [CosmosMemoryStore](adapter/azure/CosmosMemoryStore.md)
- [CosmosPropositionRepository](adapter/azure/CosmosPropositionRepository.md)

## Adapter: JDBC

`com.davidparry.factory.adapter.jdbc` in `backends/factory-jdbc`

- [JdbcContextLocks](adapter/jdbc/JdbcContextLocks.md)
- [JdbcContextRepository](adapter/jdbc/JdbcContextRepository.md)
- [JdbcEpisodeRepository](adapter/jdbc/JdbcEpisodeRepository.md)
- [JdbcImprovementStore](adapter/jdbc/JdbcImprovementStore.md)
- [JdbcMemoryAutoConfiguration](adapter/jdbc/JdbcMemoryAutoConfiguration.md)
- [JdbcMemoryStore](adapter/jdbc/JdbcMemoryStore.md)
- [JdbcModule](adapter/jdbc/JdbcModule.md)
- [JdbcPropositionRepository](adapter/jdbc/JdbcPropositionRepository.md)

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
- [ModelJarsLimitsSource](adapter/modeljars/ModelJarsLimitsSource.md)
- [ModelJarsModule](adapter/modeljars/ModelJarsModule.md)
- [ModelJarsProperties](adapter/modeljars/ModelJarsProperties.md)
- [ModelJarsScreenAutoConfiguration](adapter/modeljars/ModelJarsScreenAutoConfiguration.md)
- [ModelJarsScreenModel](adapter/modeljars/ModelJarsScreenModel.md)
- [ModelJarsScreenProperties](adapter/modeljars/ModelJarsScreenProperties.md)
- [ModelJarsSupport](adapter/modeljars/ModelJarsSupport.md)

## Adapter: MongoDB

`com.davidparry.factory.adapter.mongodb` in `backends/factory-mongodb`

- [MongoBackendProperties](adapter/mongodb/MongoBackendProperties.md)
- [MongoContextRepository](adapter/mongodb/MongoContextRepository.md)
- [MongoEpisodeRepository](adapter/mongodb/MongoEpisodeRepository.md)
- [MongoLeases](adapter/mongodb/MongoLeases.md)
- [MongoMemoryAutoConfiguration](adapter/mongodb/MongoMemoryAutoConfiguration.md)
- [MongoMemoryCollections](adapter/mongodb/MongoMemoryCollections.md)
- [MongoMemoryStore](adapter/mongodb/MongoMemoryStore.md)
- [MongoModule](adapter/mongodb/MongoModule.md)
- [MongoPropositionRepository](adapter/mongodb/MongoPropositionRepository.md)

## Adapter: Obsidian

`com.davidparry.factory.adapter.obsidian` in `backends/factory-obsidian`

- [ObsidianBackendProperties](adapter/obsidian/ObsidianBackendProperties.md)
- [ObsidianEpisodeRepository](adapter/obsidian/ObsidianEpisodeRepository.md)
- [ObsidianMemoryAutoConfiguration](adapter/obsidian/ObsidianMemoryAutoConfiguration.md)
- [ObsidianModule](adapter/obsidian/ObsidianModule.md)
- [ObsidianNotes](adapter/obsidian/ObsidianNotes.md)
- [ObsidianPropositionRepository](adapter/obsidian/ObsidianPropositionRepository.md)
- [ObsidianVault](adapter/obsidian/ObsidianVault.md)
- [ObsidianVaultCheck](adapter/obsidian/ObsidianVaultCheck.md)

## Adapter: Redis

`com.davidparry.factory.adapter.redis` in `backends/factory-redis`

- [RedisBackendProperties](adapter/redis/RedisBackendProperties.md)
- [RedisContextLocks](adapter/redis/RedisContextLocks.md)
- [RedisContextRepository](adapter/redis/RedisContextRepository.md)
- [RedisDocuments](adapter/redis/RedisDocuments.md)
- [RedisEpisodeRepository](adapter/redis/RedisEpisodeRepository.md)
- [RedisKeys](adapter/redis/RedisKeys.md)
- [RedisMemoryAutoConfiguration](adapter/redis/RedisMemoryAutoConfiguration.md)
- [RedisMemoryStore](adapter/redis/RedisMemoryStore.md)
- [RedisModule](adapter/redis/RedisModule.md)
- [RedisPersistenceCheck](adapter/redis/RedisPersistenceCheck.md)
- [RedisPropositionRepository](adapter/redis/RedisPropositionRepository.md)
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

- [AgentConfig](config/AgentConfig.md)
- [ApplicationsProperties](config/ApplicationsProperties.md)
- [AssuranceConfig](config/AssuranceConfig.md)
- [BackendConfig](config/BackendConfig.md)
- [CanaryConfig](config/CanaryConfig.md)
- [CanaryProperties](config/CanaryProperties.md)
- [ChatModelConfig](config/ChatModelConfig.md)
- [CloudConfig](config/CloudConfig.md)
- [CloudProperties](config/CloudProperties.md)
- [ComposeProperties](config/ComposeProperties.md)
- [ContextProperties](config/ContextProperties.md)
- [EpisodeConfig](config/EpisodeConfig.md)
- [GovernanceProperties](config/GovernanceProperties.md)
- [HitlConfig](config/HitlConfig.md)
- [HitlProperties](config/HitlProperties.md)
- [ImprovementConfig](config/ImprovementConfig.md)
- [ImprovementProperties](config/ImprovementProperties.md)
- [McpClientConfig](config/McpClientConfig.md)
- [McpMetaStartupCheck](config/McpMetaStartupCheck.md)
- [MemoryConfig](config/MemoryConfig.md)
- [MemoryPackConfig](config/MemoryPackConfig.md)
- [MemoryProperties](config/MemoryProperties.md)
- [ModelStartupCheck](config/ModelStartupCheck.md)
- [ModelsProperties](config/ModelsProperties.md)
- [ProfileConfig](config/ProfileConfig.md)
- [ProviderConfig](config/ProviderConfig.md)
- [RunConfig](config/RunConfig.md)
- [RunProperties](config/RunProperties.md)
- [SecurityReviewProperties](config/SecurityReviewProperties.md)
- [SecurityScanConfig](config/SecurityScanConfig.md)
- [SpecConfig](config/SpecConfig.md)
- [SpecProperties](config/SpecProperties.md)
- [TestRunProperties](config/TestRunProperties.md)

## Admin

`com.davidparry.factory.admin` in `factory-app`

- [AdminConfig](admin/AdminConfig.md)
- [AdminController](admin/AdminController.md)
- [AdminTokenFilter](admin/AdminTokenFilter.md)
- [AssuranceController](admin/AssuranceController.md)
- [ContextAdminController](admin/ContextAdminController.md)
- [GovernanceController](admin/GovernanceController.md)
- [HumanRequestController](admin/HumanRequestController.md)
- [MetricsTokenFilter](admin/MetricsTokenFilter.md)
- [PrometheusClient](admin/PrometheusClient.md)
- [PrometheusController](admin/PrometheusController.md)
- [PrometheusReadConfig](admin/PrometheusReadConfig.md)
- [RequestPath](admin/RequestPath.md)
- [RunController](admin/RunController.md)
- [RunTokenFilter](admin/RunTokenFilter.md)
- [ScreenOverrideController](admin/ScreenOverrideController.md)
- [SessionController](admin/SessionController.md)
- [WorkflowController](admin/WorkflowController.md)

## The request page's API

`com.davidparry.factory.hitl` in `factory-app`

- [ApprovalResumeWorker](hitl/ApprovalResumeWorker.md)
- [HitlApiConfig](hitl/HitlApiConfig.md)
- [HitlController](hitl/HitlController.md)
- [HitlHeaders](hitl/HitlHeaders.md)

## The A2A server

`com.davidparry.factory.a2a` in `factory-app`

- [A2aConfig](a2a/A2aConfig.md)
- [A2aController](a2a/A2aController.md)
- [A2aServer](a2a/A2aServer.md)
- [EventBusLoop](a2a/EventBusLoop.md)
- [JsonRpcTransport](a2a/JsonRpcTransport.md)
- [TaskExecutor](a2a/TaskExecutor.md)
- [WorkAgent](a2a/WorkAgent.md)

## The Git MCP server

`com.davidparry.factory.gitmcp` in `factory-git-mcp`

- [GitHubPages](gitmcp/GitHubPages.md)
- [GitMcpApplication](gitmcp/GitMcpApplication.md)
- [GitMcpConfiguration](gitmcp/GitMcpConfiguration.md)
- [GitTools](gitmcp/GitTools.md)
- [GitWorkspace](gitmcp/GitWorkspace.md)
- [ProcessCommands](gitmcp/ProcessCommands.md)

## The client MCP server

`com.davidparry.factory.clientmcp` in `factory-client-mcp`

- [ClientMcpApplication](clientmcp/ClientMcpApplication.md)
- [ClientMcpConfiguration](clientmcp/ClientMcpConfiguration.md)
- [ClientProjects](clientmcp/ClientProjects.md)
- [ClientTools](clientmcp/ClientTools.md)

## The spec MCP server

`com.davidparry.factory.specmcp` in `factory-spec-mcp`

- [SpecMcpApplication](specmcp/SpecMcpApplication.md)
- [SpecServer](specmcp/SpecServer.md)

## The spec MCP server: catalog files

`com.davidparry.factory.specmcp.catalog` in `factory-spec-mcp`

- [Acceptance](specmcp/catalog/Acceptance.md)
- [CatalogFiles](specmcp/catalog/CatalogFiles.md)
- [Decomposition](specmcp/catalog/Decomposition.md)
- [JsonText](specmcp/catalog/JsonText.md)
- [ProjectFiles](specmcp/catalog/ProjectFiles.md)
- [ProjectPaths](specmcp/catalog/ProjectPaths.md)
- [Proposal](specmcp/catalog/Proposal.md)
- [Question](specmcp/catalog/Question.md)
- [Requirement](specmcp/catalog/Requirement.md)
- [Spec](specmcp/catalog/Spec.md)
- [SpecCatalog](specmcp/catalog/SpecCatalog.md)
- [SpecException](specmcp/catalog/SpecException.md)
- [SpecFile](specmcp/catalog/SpecFile.md)
- [SpecJson](specmcp/catalog/SpecJson.md)
- [TddLog](specmcp/catalog/TddLog.md)
- [TddPhase](specmcp/catalog/TddPhase.md)
- [Wire](specmcp/catalog/Wire.md)
- [Words](specmcp/catalog/Words.md)

## The spec MCP server: validation and review

`com.davidparry.factory.specmcp.rules` in `factory-spec-mcp`

- [Asks](specmcp/rules/Asks.md)
- [Fingerprints](specmcp/rules/Fingerprints.md)
- [Ids](specmcp/rules/Ids.md)
- [Refiner](specmcp/rules/Refiner.md)
- [Validator](specmcp/rules/Validator.md)

## The spec MCP server: feature files

`com.davidparry.factory.specmcp.features` in `factory-spec-mcp`

- [FeatureDoc](specmcp/features/FeatureDoc.md)
- [FeatureEdit](specmcp/features/FeatureEdit.md)
- [FeatureSummary](specmcp/features/FeatureSummary.md)
- [Gherkin](specmcp/features/Gherkin.md)
- [ProjectFeatures](specmcp/features/ProjectFeatures.md)
- [ScenarioDoc](specmcp/features/ScenarioDoc.md)

## The spec MCP server: project facts and test setup

`com.davidparry.factory.specmcp.project` in `factory-spec-mcp`

- [Architecture](specmcp/project/Architecture.md)
- [Declared](specmcp/project/Declared.md)
- [Dependency](specmcp/project/Dependency.md)
- [GradleBuild](specmcp/project/GradleBuild.md)
- [GradleEdit](specmcp/project/GradleEdit.md)
- [Inspection](specmcp/project/Inspection.md)
- [JavaOutline](specmcp/project/JavaOutline.md)
- [Lines](specmcp/project/Lines.md)
- [Lists](specmcp/project/Lists.md)
- [Manifests](specmcp/project/Manifests.md)
- [MavenEdit](specmcp/project/MavenEdit.md)
- [MavenPom](specmcp/project/MavenPom.md)
- [MemberStubs](specmcp/project/MemberStubs.md)
- [ProjectInspector](specmcp/project/ProjectInspector.md)
- [ProjectTree](specmcp/project/ProjectTree.md)
- [Recipe](specmcp/project/Recipe.md)
- [Resources](specmcp/project/Resources.md)
- [RunSettings](specmcp/project/RunSettings.md)
- [SecurityInspector](specmcp/project/SecurityInspector.md)
- [Signatures](specmcp/project/Signatures.md)
- [SourceOutline](specmcp/project/SourceOutline.md)
- [SourceReader](specmcp/project/SourceReader.md)
- [SourceScan](specmcp/project/SourceScan.md)
- [StepMatcher](specmcp/project/StepMatcher.md)
- [Stubs](specmcp/project/Stubs.md)
- [TestSetup](specmcp/project/TestSetup.md)
- [TestSources](specmcp/project/TestSources.md)
- [ToolPath](specmcp/project/ToolPath.md)
- [Unit](specmcp/project/Unit.md)
- [Xml](specmcp/project/Xml.md)
- [XmlOutline](specmcp/project/XmlOutline.md)

## The spec MCP server: test runs

`com.davidparry.factory.specmcp.project.runner` in `factory-spec-mcp`

- [Output](specmcp/project/runner/Output.md)
- [Processes](specmcp/project/runner/Processes.md)
- [Reports](specmcp/project/runner/Reports.md)
- [Sandbox](specmcp/project/runner/Sandbox.md)
- [TestRunner](specmcp/project/runner/TestRunner.md)

## The spec MCP server: tools

`com.davidparry.factory.specmcp.tools` in `factory-spec-mcp`

- [Arguments](specmcp/tools/Arguments.md)
- [AskEdit](specmcp/tools/AskEdit.md)
- [CatalogEdit](specmcp/tools/CatalogEdit.md)
- [ProjectReads](specmcp/tools/ProjectReads.md)
- [ProjectWrites](specmcp/tools/ProjectWrites.md)
- [Replies](specmcp/tools/Replies.md)
- [SpecReads](specmcp/tools/SpecReads.md)
- [SpecTools](specmcp/tools/SpecTools.md)
- [SpecWrites](specmcp/tools/SpecWrites.md)

## The intake endpoints

`com.davidparry.factory.intake` in `factory-app`

- [AlertmanagerPayload](intake/AlertmanagerPayload.md)
- [CloudEvent](intake/CloudEvent.md)
- [Delivery](intake/Delivery.md)
- [IntakeConfig](intake/IntakeConfig.md)
- [IntakeController](intake/IntakeController.md)

## Observability

`com.davidparry.factory.observability` in `factory-core`

- [AppMeters](observability/AppMeters.md)
- [MeteredMemoryListener](observability/MeteredMemoryListener.md)
- [MeteredModelLimitsListener](observability/MeteredModelLimitsListener.md)
- [MeteredNoticeListener](observability/MeteredNoticeListener.md)
- [MeteredWorkflowObserver](observability/MeteredWorkflowObserver.md)
- [MetricTagGuard](observability/MetricTagGuard.md)
- [ObservabilityConfig](observability/ObservabilityConfig.md)
- [ObservedWorkflowObserver](observability/ObservedWorkflowObserver.md)
- [PendingEvaluations](observability/PendingEvaluations.md)

## Test contracts

`com.davidparry.factory.contract` in `factory-test-contracts`

- [Arrivals](contract/Arrivals.md)
- [BoardEventsContract](contract/BoardEventsContract.md)
- [CheckpointStoreContract](contract/CheckpointStoreContract.md)
- [ContextLocksContract](contract/ContextLocksContract.md)
- [ContextRepositoryContract](contract/ContextRepositoryContract.md)
- [ContractNames](contract/ContractNames.md)
- [EpisodeRepositoryContract](contract/EpisodeRepositoryContract.md)
- [ImprovementStoreContract](contract/ImprovementStoreContract.md)
- [LeasesContract](contract/LeasesContract.md)
- [MemoryStoreContract](contract/MemoryStoreContract.md)
- [MessageQueueContract](contract/MessageQueueContract.md)
- [MessageTopicContract](contract/MessageTopicContract.md)
- [ModuleArchitecture](contract/ModuleArchitecture.md)
- [ObjectStoreContract](contract/ObjectStoreContract.md)
- [PropositionRepositoryContract](contract/PropositionRepositoryContract.md)
- [SecretReaderContract](contract/SecretReaderContract.md)
- [SessionProjectionContract](contract/SessionProjectionContract.md)
- [SpendStoreContract](contract/SpendStoreContract.md)
- [TestCodeArchitecture](contract/TestCodeArchitecture.md)
- [UnreachableBackendContract](contract/UnreachableBackendContract.md)

## Test support

`com.davidparry.factory.testsupport` in `factory-test-contracts`

- [TestImages](testsupport/TestImages.md)
- [TrustedCertificates](testsupport/TrustedCertificates.md)

## Agent packs

Prompt text owned by this repository.

- [architecture.delivery-review](agents/architecture.delivery-review.md)
- [architecture.design-review](agents/architecture.design-review.md)
- [architecture.review](agents/architecture.review.md)
- [architecture.select](agents/architecture.select.md)
- [architecture.survey](agents/architecture.survey.md)
- [design-components](agents/design-components.md)
- [design.risks](agents/design.risks.md)
- [design.task-plan](agents/design.task-plan.md)
- [design.technical](agents/design.technical.md)
- [development.implement](agents/development.implement.md)
- [development.validate](agents/development.validate.md)
- [improvement.draft](agents/improvement.draft.md)
- [improvement.review](agents/improvement.review.md)
- [improvement.triage](agents/improvement.triage.md)
- [memory-selector](agents/memory-selector.md)
- [quality.judge](agents/quality.judge.md)
- [readiness](agents/readiness.md)
- [requirements.catalog](agents/requirements.catalog.md)
- [security.review](agents/security.review.md)
- [tests.red-review](agents/tests.red-review.md)
- [tests.scenarios](agents/tests.scenarios.md)
- [tests.setup](agents/tests.setup.md)
- [tests.unit](agents/tests.unit.md)
- [traceability](agents/traceability.md)

## Configuration files

The Spring Boot settings: application.yml, the profiles beside it, what the tests and the E2E stacks add to them, and the model profiles.

- [application.yml](files/configuration/application-yml.md)
- [application-aws.yml](files/configuration/application-aws-yml.md)
- [application-client-mcp.yml](files/configuration/application-client-mcp-yml.md)
- [application-cloudfoundry.yml](files/configuration/application-cloudfoundry-yml.md)
- [application-gcp.yml](files/configuration/application-gcp-yml.md)
- [application-git-mcp.yml](files/configuration/application-git-mcp-yml.md)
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
- [models/profiles.yml](files/configuration/models-profiles-yml.md)

## Database migrations

The Flyway migrations that build the Postgres schema the jdbc module keeps memory in.

- [V1__memory.sql](files/migrations/V1__memory-sql.md)
- [V2__memory_provenance.sql](files/migrations/V2__memory_provenance-sql.md)
- [V3__episodes.sql](files/migrations/V3__episodes-sql.md)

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
- [test-branch.feature](files/features/test-branch-feature.md)

## Test suites

The E2E and live suites: the application against real backends, real models and the deployment stacks, each run by its own Maven profile or by every verify.

- [A2aServerIT](files/suites/A2aServerIT.md)
- [AgentBenchOllamaIT](files/suites/AgentBenchOllamaIT.md)
- [BackendBootIT](files/suites/BackendBootIT.md)
- [ChuckSmokeE2EIT](files/suites/ChuckSmokeE2EIT.md)
- [DeliveryJudgeModelJarsIT](files/suites/DeliveryJudgeModelJarsIT.md)
- [DesignAnthropicIT](files/suites/DesignAnthropicIT.md)
- [DesignFallbackOllamaIT](files/suites/DesignFallbackOllamaIT.md)
- [DisabledModelOllamaIT](files/suites/DisabledModelOllamaIT.md)
- [FactoryStackE2EIT](files/suites/FactoryStackE2EIT.md)
- [JdbcProfileIT](files/suites/JdbcProfileIT.md)
- [LocalLimitsCheckIT](files/suites/LocalLimitsCheckIT.md)
- [ModelLimitsOllamaIT](files/suites/ModelLimitsOllamaIT.md)
- [ModelProvidersE2EIT](files/suites/ModelProvidersE2EIT.md)
- [PackagedJarIT](files/suites/PackagedJarIT.md)
- [PinnedBuildOllamaIT](files/suites/PinnedBuildOllamaIT.md)
- [PromptCacheOllamaIT](files/suites/PromptCacheOllamaIT.md)
- [ReviewModelJarsIT](files/suites/ReviewModelJarsIT.md)
- [ReviewOllamaIT](files/suites/ReviewOllamaIT.md)
- [RoutingScenarioOllamaIT](files/suites/RoutingScenarioOllamaIT.md)
- [ScreenModelJarsIT](files/suites/ScreenModelJarsIT.md)
- [SpecCallsIT](files/suites/SpecCallsIT.md)
- [TestChainIT](files/suites/TestChainIT.md)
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
- [local/services.sh](files/cloudfoundry/local-services-sh.md)
- [local/vcap-services.json](files/cloudfoundry/local-vcap-services-json.md)
- [manifest.yml](files/cloudfoundry/manifest-yml.md)
- [vars-production.yml](files/cloudfoundry/vars-production-yml.md)
- [vars-staging.yml](files/cloudfoundry/vars-staging-yml.md)

## Local services

Postgres, Redis, MongoDB and Kafka for trying the factory on this machine, outside the end-to-end suite.

- [compose.yaml](files/local/compose-yaml.md)
- [git-hooks/pre-commit.sh](files/local/git-hooks-pre-commit-sh.md)
- [git-hooks/pre-push.sh](files/local/git-hooks-pre-push-sh.md)
- [live-delivery.sh](files/local/live-delivery-sh.md)
- [live-stack.sh](files/local/live-stack-sh.md)
- [live-ui.sh](files/local/live-ui-sh.md)
- [run.sh](files/local/run-sh.md)
- [try.sh](files/local/try-sh.md)

## Prometheus

The scrape configuration and the alert rules for the factory's meters, with the rules' own tests.

- [prometheus.yml](files/prometheus/prometheus-yml.md)
- [rules/guardrails.yml](files/prometheus/rules-guardrails-yml.md)
- [rules/guardrails.test.yml](files/prometheus/rules-guardrails-test-yml.md)

## Build and CI

The GitHub workflows, the local command that runs them, who reviews a change to the code that checks the factory's work, the SpotBugs exclude filter, and the build tools factory-app runs on the sources as single-file Java programs.

- [ci.yml](files/build/ci-yml.md)
- [deploy.yml](files/build/deploy-yml.md)
- [live.yml](files/build/live-yml.md)
- [live-delivery.yml](files/build/live-delivery-yml.md)
- [pages.yml](files/build/pages-yml.md)
- [CODEOWNERS](files/build/CODEOWNERS.md)
- [dependabot.yml](files/build/dependabot-yml.md)
- [ci.sh](files/build/ci-sh.md)
- [spotbugs-exclude.xml](files/build/spotbugs-exclude-xml.md)
- [Chapters](files/build/Chapters.md)
- [CoverageGate](files/build/CoverageGate.md)
