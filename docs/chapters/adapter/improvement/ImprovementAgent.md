# ImprovementAgent

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementAgent.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementAgent.java).

## The type

The improvement loop, as one Embabel agent: it triages a stopped pass, then drafts and reviews one allowlisted change in an Embabel `RepeatUntilAcceptable` loop of at most two drafts. Each step runs on its pack's role, with its `prompts/<id>.jinja` template and a typed reply. It is not a factory run, so the replay does not record it.

Annotations: `@Agent(name = ImprovementAgent.NAME, description = "Triage a stopped factory pass, then draft and review one change")`.

Public surface:

- `String NAME = "factory-improvement"`
- `Decision judge(ImprovementCase input, ActionContext context, ImprovementSteps steps)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `ImprovementAgent.judge` uses `ActionContext`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. ImprovementAgent uses `LlmOptions` in this file.

## Training

1. What is `ImprovementAgent` responsible for?
2. Which methods does `ImprovementAgent` expose?
3. What does the test `anAcceptedDraftBecomesThePacksChange` cover?

### Answers

1. The improvement loop, as one Embabel agent: it triages a stopped pass, then drafts and reviews one allowlisted change in an Embabel `RepeatUntilAcceptable` loop of at most two drafts.
2. `judge`.
3. `anAcceptedDraftBecomesThePacksChange` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementAgentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementAgentTest.java) is the first test of `ImprovementAgent`. It exercises the behavior named by that method: an accepted draft becomes the packs change. Other tests in that file: `aDraftOutsideTheAllowlistIsDraftedOnceMoreWithItsRejection`, `draftsTheReviewNeverAcceptsLeaveAnInstructionThatIsNotPublished`, `aTriageThatFailsKeepsAJudgmentOnThePassesFirstAgent`.
