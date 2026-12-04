# Stage

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/Stage.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/Stage.java).

## The type

Where a run's pass stands, as Embabel's state machine holds it: each stage's action returns the next stage, and Embabel hides the stage it leaves. A run screens the text sent to it, has the readiness agent judge it, waits for answers while the verdict asks for them, runs the design steps in order, and ends in one of the four goals. Judging and designing are the `FactoryPass` agent's actions on their stage, which gives them the run's retry.

Annotations: `@State`, `@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "stage")`, `@JsonSubTypes({ @JsonSubTypes.Type(value = Stage.Screening.class, name = "screening"), @JsonSubTypes.Type(value = Stage.Judging.class, name = "judging"), @JsonSubTypes.Type(value = Stage.AwaitingAnswers.class, name = "awaiting-answers"), @JsonSubTypes.Type(value = Stage.Designing.class, name = "designing"), @JsonSubTypes.Type(value = Stage.AwaitingPerson.class, name = "awaiting-person"), @JsonSubTypes.Type(value = Stage.Done.class, name = "done"), @JsonSubTypes.Type(value = Stage.Escalated.class, name = "escalated"), @JsonSubTypes.Type(value = Stage.Failed.class, name = "failed"), @JsonSubTypes.Type(value = Stage.Stopped.class, name = "stopped") })`.

Public surface:

- `Stage again()`: This stage again, as a value the blackboard has not hidden.

Nested record `Stage.Screening`: The screen reads the requirements, every answer and every decision note before an agent does, then the run goes on to `then`, or to judging round `round` when it is null.

- `Screening(int round, Stage then, String visit)`
- `Screening(int round)`
- `Screening(int round, Stage then)`
- `Stage screen(RequirementsDocument requirements, OperationContext context, PassSteps steps)`
- `Stage again()`

Nested record `Stage.Judging`: The readiness agent judges the requirements in clarification round `round`.

- `Judging(int round, String visit)`
- `Judging(int round)`
- `Stage again()`

Nested record `Stage.AwaitingAnswers`: The run waits for answers to the questions of round `round`'s verdict.

- `AwaitingAnswers(int round, List<String> questions, String visit)`
- `AwaitingAnswers(int round, List<String> questions)`
- `Stage await()`
- `Stage again()`

Nested record `Stage.Designing`: Design step `agent` runs: the component draft, the risks, the task plan or the report.

- `Designing(String agent, String visit)`
- `Designing(AgentId agent)`
- `Stage again()`

Nested record `Stage.AwaitingPerson`: The run waits for a person's decision on request `request`: a review of a step's output or a decision on a step that kept failing.

- `AwaitingPerson(String request, Stage rerun, Stage approved, String visit)`
- `AwaitingPerson(String request, Stage rerun, Stage approved)`
- `Stage await()`
- `Stage again()`

Nested record `Stage.Done`: The design is complete and traced.

- `Done(String visit)`
- `Done()`
- `Outcome complete()`
- `Stage again()`

Nested record `Stage.Escalated`: The run cannot get further alone, for `reason`.

- `Escalated(String reason, String visit)`
- `Escalated(String reason)`
- `Outcome escalate()`
- `Stage again()`

Nested record `Stage.Failed`: A step hit a failure retrying cannot fix, or a person rejected its output.

- `Failed(String reason, String visit)`
- `Failed(String reason)`
- `Outcome fail()`
- `Stage again()`

Nested record `Stage.Stopped`: The kill switch or the run's deadline stopped it before its next step.

- `Stopped(String reason, String visit)`
- `Stopped(String reason)`
- `Outcome stop()`
- `Stage again()`

Implemented by [Stage.AwaitingAnswers](Stage.md), [Stage.AwaitingPerson](Stage.md), [Stage.Designing](Stage.md), [Stage.Done](Stage.md), [Stage.Escalated](Stage.md), [Stage.Failed](Stage.md), [Stage.Judging](Stage.md), [Stage.Screening](Stage.md) and [Stage.Stopped](Stage.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel agents and actions.** An @Agent class holds @Action methods, and Embabel's goal-oriented planner chains them by their types: an action can run once the blackboard holds an object of each type it takes, what it returns goes onto the blackboard, and the planner plans again after every action. A @State type is a state machine whose states carry actions of their own; when one returns the next state, Embabel hides the state it leaves. @AchievesGoal marks an action that ends the process at a goal, and @Provided a parameter the platform supplies rather than the blackboard. FactoryPass is the factory's pass, Stage's records are its states from screening to its four goals, and ImprovementAgent is a second agent, which judges a stopped pass. In `Stage`: `@AchievesGoal` on `Done.complete`, `Escalated.escalate`, `Failed.fail` and `Stopped.stop`; `@Action` on `Screening.screen`, `AwaitingAnswers.await`, `AwaitingPerson.await`, `Done.complete` and 3 more; `@Provided` in `Screening.screen`; `@State` on `Stage`.
- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `Stage`: `OperationContext` in `Screening.screen`.
- **Embabel waits.** How a process waits for a person. An action throws AwaitableResponseException with an Awaitable, and the process goes WAITING with the awaitable on its blackboard; an AwaitableResponse later resumes it, and the awaitable's onResponse changes the blackboard and returns its ResponseImpact. QuestionsRequest waits for answers to a readiness verdict and PersonRequest for a person's decision; Stage's two waiting states throw them. In `Stage`: `AwaitableResponseException` in `AwaitingAnswers.await` and `AwaitingPerson.await`.
- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document over Cosmos DB's limit is refused before it is sent. Stage uses `JsonSubTypes` in this file.

## Training

1. What is `Stage` responsible for?
2. Which methods does `Stage` expose?
3. What does the test `aStageTheRunComesBackToIsANewValueWithTheSameContent` cover?
4. Which Embabel pieces does `Stage` use, and where?

### Answers

1. Where a run's pass stands, as Embabel's state machine holds it: each stage's action returns the next stage, and Embabel hides the stage it leaves.
2. `again`.
3. `aStageTheRunComesBackToIsANewValueWithTheSameContent` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/StageTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/StageTest.java) is the first test of `Stage`. It exercises the behavior named by that method: a stage the run comes back to is a new value with the same content. Other tests in that file: `aWaitForAPersonRenewsWhereEachDecisionSendsTheRun`, `aBlankVisitIsReplacedAndAStoredOneKept`, `eachEndGivesItsOutcome`.
4. Embabel agents and actions: `@AchievesGoal` on `Done.complete`, `Escalated.escalate`, `Failed.fail` and `Stopped.stop`; `@Action` on `Screening.screen`, `AwaitingAnswers.await`, `AwaitingPerson.await`, `Done.complete` and 3 more; `@Provided` in `Screening.screen`; `@State` on `Stage`. Embabel operation context: `OperationContext` in `Screening.screen`. Embabel waits: `AwaitableResponseException` in `AwaitingAnswers.await` and `AwaitingPerson.await`.
