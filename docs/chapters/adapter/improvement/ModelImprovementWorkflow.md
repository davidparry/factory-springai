# ModelImprovementWorkflow

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ModelImprovementWorkflow.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ModelImprovementWorkflow.java).

## The type

Runs triage, draft, and review on the decision model, or on `factory.models.agents.improvement.*` when that override is set. The calls do not go through the factory run, so they are not recorded and cannot enqueue another pass. A draft whose paths do not belong to the triaged agent is rejected once and drafted again.

Public surface:

- `ModelImprovementWorkflow(GuardedChatClientFactory chatClients, ClasspathAgentPackLoader packs, ImprovementStore store, JsonMapper json)`
- `Decision decide(LeasedPass pass, List<ReplayTurn> turns)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ModelImprovementWorkflow uses `Logger` in this file.
- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. ModelImprovementWorkflow uses `ChatClient` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. The `ModelImprovementWorkflow` constructor takes `JsonMapper`.

## Training

1. What is `ModelImprovementWorkflow` responsible for?
2. Which methods does `ModelImprovementWorkflow` expose?
3. What does the test `aTriageThatFailsIsKeptAsAnInstructionForTheFirstAgentThatRan` cover?

### Answers

1. Runs triage, draft, and review on the decision model, or on `factory.models.agents.improvement.*` when that override is set.
2. `decide`.
3. `aTriageThatFailsIsKeptAsAnInstructionForTheFirstAgentThatRan` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ModelImprovementWorkflowTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ModelImprovementWorkflowTest.java) is the first test of `ModelImprovementWorkflow`. It exercises the behavior named by that method: a triage that fails is kept as an instruction for the first agent that ran. Other tests in that file: `aTriageThatNamesNoAgentIsKeptForTheFirstAgentThatRan`, `aPassWhereNoAgentRanIsKeptForTheScreen`, `anUnknownVerdictAndChangeKindAreKeptAsAMissedInstructionWithoutADraft`, `anAcceptedCodeChangeIsDraftedWithTheAgentsEarlierJudgments`, `anAcceptedConfigurationChangeKeepsTheReviewersSuggestion`, `aDraftWithNoAllowedFilesIsDraftedAgainAndAnUnreadableReviewRejectsIt`, `aDraftThatEditsAPacksAgentMdIsRefusedEvenWhenTheReviewAcceptsIt`, `aReviewThatRejectsWithoutAReasonIsDraftedAgain`, `anEmptyDraftReplyIsKeptAsAnInstruction`.
