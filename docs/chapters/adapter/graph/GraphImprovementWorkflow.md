# GraphImprovementWorkflow

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/GraphImprovementWorkflow.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/GraphImprovementWorkflow.java).

## The type

Judges a pass on a Spring AI Agent graph. Triage, draft and review are `ChatClientAgent` subagents on the decision model, or on `factory.models.agents.improvement.*` when that override is set, and their replies are read as structured output. They run isolated, so a pass keeps no conversation and its board stays the only history, and their calls do not go through the factory run, so they are not recorded and cannot enqueue another pass. A draft that review or the allowlist rejects is drafted and reviewed once more, by a second pair of nodes. A node that cannot go on decides the pass, and the graph ends at the first decision.

Public surface:

- `GraphImprovementWorkflow(GuardedChatClientFactory chatClients, ClasspathAgentPackLoader packs, ImprovementStore store, TokenEstimators estimators, ContextSettings settings, FailureClassifier failures)`
- `GraphImprovementWorkflow(ClasspathAgentPackLoader packs, ImprovementStore store, Function<AgentId, ChatClient.Builder> clients)`: A workflow whose agents' chat clients come from `clients`, for the agent bench and tests.
- `Decision decide(LeasedPass pass, List<ReplayTurn> turns)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. GraphImprovementWorkflow uses `Logger` in this file.
- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. GraphImprovementWorkflow uses `Agent` in this file.
- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. The `GraphImprovementWorkflow` constructor takes `ChatClient`.
- **Spring AI `BeanOutputConverter`.** Turns a record into the JSON schema the model must fill, and parses the reply back into that record. GraphImprovementWorkflow uses `BeanOutputConverter` in this file.
- **Spring AI graphs.** Typed graphs of nodes and edges. Each node has an input and an output type, and the edges out of a node are tested in the order they were added. Spring AI Agent walks them. GraphImprovementWorkflow uses `Graph` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. GraphImprovementWorkflow uses `JacksonException` in this file.

## Training

1. What is `GraphImprovementWorkflow` responsible for?
2. Which methods does `GraphImprovementWorkflow` expose?
3. What does the test `aTriageThatFailsIsKeptAsAnInstructionForTheFirstAgentThatRan` cover?

### Answers

1. Judges a pass on a Spring AI Agent graph.
2. `decide`.
3. `aTriageThatFailsIsKeptAsAnInstructionForTheFirstAgentThatRan` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphImprovementWorkflowTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphImprovementWorkflowTest.java) is the first test of `GraphImprovementWorkflow`. It exercises the behavior named by that method: a triage that fails is kept as an instruction for the first agent that ran. Other tests in that file: `aTriageThatNamesNoAgentIsKeptForTheFirstAgentThatRan`, `aPassWhereNoAgentRanIsKeptForTheScreen`, `anUnknownVerdictAndChangeKindAreKeptAsAMissedInstructionWithoutADraft`, `anAcceptedCodeChangeIsDraftedWithTheAgentsEarlierJudgments`, `anAcceptedConfigurationChangeKeepsTheReviewersSuggestion`, `aDraftWithNoAllowedFilesIsDraftedAgainAndAnUnreadableReviewRejectsIt`, `aDraftWhoseFilesAreNotAListOfFilesCannotBeRead`, `aDraftsFilesWithoutAPathOrContentAreLeftOut`, `aDraftThatEditsAPacksAgentMdIsRefusedEvenWhenTheReviewAcceptsIt`, `anAllowedFileOfAnotherKindOfChangeIsRefused`, `aPackChangeMayEditTheDirectoryThePackShipsInWhenItIsNotNamedForTheAgent`, `aBlankSuggestionIsReplacedLikeAMissingOne`, `aReviewThatRejectsWithoutAReasonIsDraftedAgain`, `aReviewThatRejectsGivesItsReasonToTheRedraft`, `anEmptyDraftReplyIsKeptAsAnInstruction`, `aRedraftThatFailsIsKeptAsAnInstruction`, `eachAgentIsAskedWithItsPacksSystemPromptAndTheSchemaOfItsReply`, `eachAgentSeesOnlyItsOwnRequest`, `aWorkflowOnTheFactorysModelsResolvesEachAgentsDecisionModelOnItsFirstCall`, `aLargeReplayFitsEachStagesOwnWindowAndRetainsTerminalEvidence`, `aReviewWhoseRequiredDraftCannotFitBecomesADiagnosticWithoutModelOrPublicationCalls`, `aTriagePreflightFailureUsesTheRecordedTerminalStepWithoutBuildingAClient`, `aTruncatedOrUnparseableStageIsKeptAsADiagnostic`, `evidenceThatCannotFitTheRemainingWindowIsADiagnostic`, `evidenceThatFitsThePrefixButNotTheWindowIsADiagnostic`.
