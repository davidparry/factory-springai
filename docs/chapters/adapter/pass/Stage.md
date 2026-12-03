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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. Stage uses `AchievesGoal` in this file.
- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document over Cosmos DB's limit is refused before it is sent. Stage uses `JsonSubTypes` in this file.

## Training

1. What is `Stage` responsible for?
2. Which methods does `Stage` expose?
3. What does the test `aStageTheRunComesBackToIsANewValueWithTheSameContent` cover?

### Answers

1. Where a run's pass stands, as Embabel's state machine holds it: each stage's action returns the next stage, and Embabel hides the stage it leaves.
2. `again`.
3. `aStageTheRunComesBackToIsANewValueWithTheSameContent` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/StageTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/StageTest.java) is the first test of `Stage`. It exercises the behavior named by that method: a stage the run comes back to is a new value with the same content. Other tests in that file: `aWaitForAPersonRenewsWhereEachDecisionSendsTheRun`, `aBlankVisitIsReplacedAndAStoredOneKept`, `eachEndGivesItsOutcome`.
