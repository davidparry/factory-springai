# AgentConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/AgentConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/AgentConfig.java).

## The type

The Java side of each agent: its binding of typed input and output and any output guard, the `AgentCatalog` that joins every binding to its pack, and the board and memory-search tools a pack can ask for. Policy (model role, prompt, skills, tools, memories) is loaded from the packs under `classpath:agents/`.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `AgentBinding<ArchitectureSurvey, ArchitectureBrief> architectureSurveyBinding()`
- `AgentBinding<RequirementsDocument, ReadinessVerdict> readinessBinding(CheckoutSessions sessions)`
- `AgentBinding<RequirementsDocument, CatalogDraft> requirementsCatalogBinding(CheckoutSessions sessions)`
- `AgentBinding<ComponentBrief, ComponentDraft> designComponentsBinding()`
- `AgentBinding<RequirementsDocument, RiskList> designRisksBinding(MemoryCodec codec)`
- `AgentBinding<TaskPlanBrief, TaskPlan> designTaskPlanBinding(MemoryCodec codec)`
- `AgentBinding<RequirementsAndDraft, TraceabilityReport> traceabilityBinding(MemoryCodec codec)`
- `AgentBinding<DesignReviewBrief, DesignReview> designReviewBinding(MemoryCodec codec)`
- `AgentBinding<RequirementsAndDraft, TechnicalDesign> designTechnicalBinding(MemoryCodec codec)`
- `AgentBinding<TestingBrief, TestSetupPlan> testsSetupBinding()`
- `AgentBinding<TestingBrief, ScenarioDraft> testsScenariosBinding(SessionRepositories repositories)`
- `AgentBinding<TestingBrief, RedTests> testsUnitBinding(SessionRepositories repositories)`
- `AgentBinding<RedFailureReview, RedFailureReview.Judgment> redFailureReviewBinding()`
- `AgentBinding<ReviewBrief, ArchitectureReview> architectureReviewBinding(SessionRepositories repositories)`
- `AgentBinding<DeliveryBrief, DevelopmentDraft> developmentImplementBinding()`
- `AgentBinding<DeliveryBrief, DeliveryReview> developmentValidateBinding()`
- `AgentBinding<DeliveryBrief, DeliveryReview> architectureDeliveryReviewBinding()`
- `AgentBinding<JudgeBrief, Assessment> qualityJudgeBinding()`
- `AgentBinding<SecurityBrief, SecurityReview> securityReviewBinding()`
- `AgentBinding<OptionBrief, OptionScores> architectureSelectBinding()`
- `AgentBinding<MemorySelectionRequest, ContextSelection> memorySelectorBinding()`
- `AgentCatalog agentCatalog(List<AgentBinding<?, ?>> bindings, AgentComposer composer)`: Joins every binding to its classpath pack; a pack or a binding left without the other fails startup.
- `NamedTool architectureAreaTool(CheckoutSessions checkouts, MemoryStore memory, MemoryCodec codec)`: One stored area of a surveyed repository, for packs that list `architecture-area`.
- `NamedTool boardTool(MemoryStore memory)`: Read-only board access for packs that list the `board` tool.
- `NamedTool memorySearchTool(LongTermMemory longTerm)`: Long-term memory search for packs that set `long-term.search-tool`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AgentConfig uses `Bean` in this file.

## Training

1. What is `AgentConfig` responsible for?
2. Which beans does `AgentConfig` define?
3. What does the test `aDeliveryReviewIsCheckedOnlyWhenTheBriefHasEvidence` cover?

### Answers

1. The Java side of each agent: its binding of typed input and output and any output guard, the `AgentCatalog` that joins every binding to its pack, and the board and memory-search tools a pack can ask for.
2. `architectureSurveyBinding`, `readinessBinding`, `requirementsCatalogBinding`, `designComponentsBinding`, `designRisksBinding`, `designTaskPlanBinding`, `traceabilityBinding`, `designReviewBinding`, `designTechnicalBinding`, `testsSetupBinding`, `testsScenariosBinding`, `testsUnitBinding`, `redFailureReviewBinding`, `architectureReviewBinding`, `developmentImplementBinding`, `developmentValidateBinding`, `architectureDeliveryReviewBinding`, `qualityJudgeBinding`, `securityReviewBinding`, `architectureSelectBinding`, `memorySelectorBinding`, `agentCatalog`, `architectureAreaTool`, `boardTool`, `memorySearchTool`.
3. `aDeliveryReviewIsCheckedOnlyWhenTheBriefHasEvidence` in [factory-core/src/test/java/com/davidparry/factory/config/AgentConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/AgentConfigTest.java) is the first test of `AgentConfig`. It exercises the behavior named by that method: a delivery review is checked only when the brief has evidence. Other tests in that file: `theSecurityAndSelectionAgentsLeaveTheRecordToTheFactory`, `theReviewersMustScoreEveryComparedOption`.
