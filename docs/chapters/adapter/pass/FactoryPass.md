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

- **Embabel agents and actions.** An @Agent class holds @Action methods, and Embabel's goal-oriented planner chains them by their types: an action can run once the blackboard holds an object of each type it takes, what it returns goes onto the blackboard, and the planner plans again after every action. A @State type is a state machine whose states carry actions of their own; when one returns the next state, Embabel hides the state it leaves. @AchievesGoal marks an action that ends the process at a goal, and @Provided a parameter the platform supplies rather than the blackboard. FactoryPass is the factory's pass, Stage's records are its states from screening to its four goals, and ImprovementAgent is a second agent, which judges a stopped pass. In `FactoryPass`: `@Action` on `begin`, `judge` and `design`; `@Agent` on `FactoryPass`; `@Provided` in `judge` and `design`.
- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `FactoryPass`: `OperationContext` in `judge` and `design`.

## Training

1. What is `FactoryPass` responsible for?
2. Which methods does `FactoryPass` expose?
3. What does the test `aReadyVerdictLeadsThroughEveryDesignStepToACompletedRun` cover?
4. Which Embabel pieces does `FactoryPass` use, and where?

### Answers

1. The factory's run, as one Embabel agent: a run starts at the screen, and its `Stage`s take it from there to one of four goals.
2. `begin`, `judge`, `design`.
3. `aReadyVerdictLeadsThroughEveryDesignStepToACompletedRun` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/FactoryPassTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/FactoryPassTest.java) is the first test of `FactoryPass`. It exercises the behavior named by that method: a ready verdict leads through every design step to a completed run. Other tests in that file: `theJudgesRulesAreItsSystemPromptAndTheRequirementsItsMessage`, `theJudgesPromptsLeaveOutTheDateThatEmbabelGivesTheDesignSteps`, `aRunWithoutRequirementsEscalatesWithoutAskingAModel`, `aVerdictWithoutAStatusEscalates`, `questionsWaitForAnAnswerAndTheNextRoundReadsIt`, `aRunThatStillNeedsAnswersAfterItsLastRoundEscalates`, `aFinishedRunIsReturnedAsItStandsAndKeepsALateAnswer`, `aWorkWithoutARunHasNothingToShowAndCannotBeAnswered`, `theScreenRefusesAnInjectionUntilAReviewerAllowsIt`, `aTransientFailureIsTriedAgain`, `aToolCalledPastItsCapFailsTheTryInsteadOfAnsweringTheModel`, `failuresInARowEscalate`, `aFatalFailureFailsTheRun`, `anUnparseableReplyIsTriedAgainAndAPlanThatDoesNotTraceIsSentBackWithWhatIsWrong`, `aPlanThatStillDoesNotTraceWhenSentBackFailsItsTry`, `theKillSwitchStopsARunBeforeItsNextStep`, `anOwnerAndARiskTierAreKeptWithTheRun`.
4. Embabel agents and actions: `@Action` on `begin`, `judge` and `design`; `@Agent` on `FactoryPass`; `@Provided` in `judge` and `design`. Embabel operation context: `OperationContext` in `judge` and `design`.
