# FactoryPass

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/FactoryPass.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/FactoryPass.java).

## The type

The factory's run, as one Embabel agent: a run starts at the screen, and its `Stage`s take it from there to one of four goals. Embabel's planner picks each next action from the stage on the blackboard, its budget and early-termination policies stop a run that runs too long, and its process repository keeps the run while it waits for people.

Annotations: `@Agent(name = FactoryPass.NAME, description = "Judge requirements, ask people what is missing, then design, plan and trace them")`.

Public surface:

- `String NAME = "factory-pass"`
- `String RETRY = "factory.runs.retry"`: Where a step's tries are configured: `max-attempts` and its backoff.
- `Stage begin(RequirementsDocument requirements)`
- `Stage judge(Stage.Judging judging, RequirementsDocument requirements, OperationContext context, PassSteps steps)`
- `Stage design(Stage.Designing designing, RequirementsDocument requirements, OperationContext context, PassSteps steps)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `FactoryPass.judge` uses `OperationContext`.

## Training

1. What is `FactoryPass` responsible for?
2. Which methods does `FactoryPass` expose?
3. What does the test `aReadyVerdictLeadsThroughEveryDesignStepToACompletedRun` cover?

### Answers

1. The factory's run, as one Embabel agent: a run starts at the screen, and its `Stage`s take it from there to one of four goals.
2. `begin`, `judge`, `design`.
3. `aReadyVerdictLeadsThroughEveryDesignStepToACompletedRun` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/FactoryPassTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/FactoryPassTest.java) is the first test of `FactoryPass`. It exercises the behavior named by that method: a ready verdict leads through every design step to a completed run. Other tests in that file: `theJudgesRulesAreItsSystemPromptAndTheRequirementsItsMessage`, `theJudgesPromptsLeaveOutTheDateThatEmbabelGivesTheDesignSteps`, `aRunWithoutRequirementsEscalatesWithoutAskingAModel`, `aVerdictWithoutAStatusEscalates`, `questionsWaitForAnAnswerAndTheNextRoundReadsIt`, `aRunThatStillNeedsAnswersAfterItsLastRoundEscalates`, `aFinishedRunIsReturnedAsItStandsAndKeepsALateAnswer`, `aWorkWithoutARunHasNothingToShowAndCannotBeAnswered`, `theScreenRefusesAnInjectionUntilAReviewerAllowsIt`, `aTransientFailureIsTriedAgain`, `aToolCalledPastItsCapFailsTheTryInsteadOfAnsweringTheModel`, `failuresInARowEscalate`, `aFatalFailureFailsTheRun`, `anUnparseableReplyIsTriedAgainAndAPlanThatDoesNotTraceIsSentBackWithWhatIsWrong`, `aPlanThatStillDoesNotTraceWhenSentBackFailsItsTry`, `theKillSwitchStopsARunBeforeItsNextStep`, `anOwnerAndARiskTierAreKeptWithTheRun`.
