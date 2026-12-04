# The pass is an Embabel agent

`REQ-1` arrives with its requirements text. Nothing in the factory loops over the steps to run it. [FactoryPass](chapters/adapter/pass/FactoryPass.md) declares actions, [Stage](chapters/adapter/pass/Stage.md) declares states, and Embabel's planner decides what runs next. This lesson follows `REQ-1` from its first action to its goal, and shows what each annotation and the blackboard do.

## An agent is a set of actions

`FactoryPass` is annotated `@Agent(name = "factory-pass")`, and it has three `@Action` methods:

- `begin(RequirementsDocument)` returns `Stage.Screening(1)`.
- `judge(Stage.Judging, RequirementsDocument, OperationContext, @Provided PassSteps)` runs one readiness round and returns the next stage.
- `design(Stage.Designing, RequirementsDocument, OperationContext, @Provided PassSteps)` runs one design step and returns the next stage.

An action's parameters are its preconditions. Embabel's planner can run `begin` once a `RequirementsDocument` is on the blackboard, `judge` once a `Judging` stage is, and `design` once a `Designing` stage is. What an action returns goes on the blackboard. After every action, the planner plans again from what the blackboard holds. Some parameters do not come from the blackboard: Embabel hands each action its `OperationContext`, and `@Provided` marks `PassSteps` as one the platform supplies.

`judge` and `design` carry `canRerun = true`. Without it, Embabel runs an action at most once per process. Readiness runs once per clarification round, and `design` once per design step, so both must run again.

## The stages are a state machine

`Stage` is a sealed interface annotated `@State`. Its records are `Screening`, `Judging`, `AwaitingAnswers`, `Designing`, `AwaitingPerson`, `Done`, `Escalated`, `Failed` and `Stopped`. A state can carry actions of its own:
- `Screening.screen` runs the input screen.
- `AwaitingAnswers.await` and `AwaitingPerson.await` make the run wait.
- `Done.complete`, `Escalated.escalate`, `Failed.fail` and `Stopped.stop` are the four goals. Each is marked `@AchievesGoal` and returns the run's [Outcome](chapters/adapter/pass/Outcome.md).

When an action returns the next stage, Embabel hides the stage it leaves, so only one stage is live at a time.

Judging and designing are `FactoryPass`'s actions on their stage, not the stage's own. Embabel gives an agent's action the retry policy its `actionRetryPolicyExpression` names, here `factory.runs.retry`. A `@State` action gets only Embabel's default retry.

The blackboard hides an object by equality: once a value is hidden, every object equal to it is left out. So each stage carries a `visit` id, and `again()` returns the same stage with a new one. A stage the run comes back to is then a new value, never one that is already hidden. That matters when a person sends `design.components` back: the run returns to a `Designing("design.components")` that is equal in content to the one it left.

## REQ-1, action by action

1. [EmbabelRuns](chapters/adapter/pass/EmbabelRuns.md) binds the `RequirementsDocument` to a new process. The planner runs `begin`, which returns `Screening(1)`.
2. `Screening.screen` finds the text clean and returns `Judging(1)`.
3. `judge` gets a `READY` verdict and returns `Designing("design.components")`.
4. `design` runs four times, because each design step returns the next one: `design.components`, `design.risks`, `design.task-plan`, then `traceability`, which returns `Done`.
5. `Done.complete` returns `Outcome(completed)`, and the process is `COMPLETED` at that goal.

Had the verdict asked questions, `judge` would have returned `AwaitingAnswers(1, questions)`, and its `await` would have made the process wait. Lesson 6 follows that path.

## The blackboard is the run's state

At its end, `REQ-1`'s blackboard holds:
- the `RequirementsDocument`;
- the [RunStart](chapters/adapter/pass/RunStart.md) with its context ids, and the `RunGovernance`;
- one [StepAttempt](chapters/domain/agent/StepAttempt.md) for every try of every step;
- each step's output: the `ReadinessVerdict`, `ComponentDraft`, `RiskList`, `TaskPlan` and `TraceabilityReport`;
- each stage it passed through, kept but hidden;
- the `Outcome`.

Actions read it through their `OperationContext`. `last` reads the newest object of a type, and `objectsOfType` reads them all. A hidden object is kept, and the snapshot saves it, but Embabel leaves every object equal to it out of what anyone reads. [DesignChecks](chapters/adapter/pass/DesignChecks.md) checks a task plan against the run's `ComponentDraft`. It reads that through `AgentProcess.get()`, which is the process Embabel is running on the current thread.

The factory keeps no run tables of its own. The process's snapshot is the run's record, as lesson 6 shows.

## What you see

`GET /api/admin/works/REQ-1` returns the run's blackboard, oldest first and without its hidden objects, with its contexts and long-term propositions. The admin work page shows the same. The training answers in the [FactoryPass](chapters/adapter/pass/FactoryPass.md) and [Stage](chapters/adapter/pass/Stage.md) chapters list every annotation and the member it is on.

## Training

1. What lets `design` run after `judge` returned `Designing("design.components")`?
2. Why are judging and designing actions of `FactoryPass` rather than of their stages?
3. Why does each stage carry a `visit` id?

### Answers

1. Embabel's planner. `design` takes a `Stage.Designing`, which is now on the blackboard. The `Judging` stage was hidden when `judge` returned.
2. Embabel gives an agent's action the retry its `actionRetryPolicyExpression` names, `factory.runs.retry`, and a `@State` action only its default retry.
3. The blackboard hides an object by equality. A stage the run returns to must be a new value, or Embabel would take it for the hidden one.

## Exercise

You add a design step, `design.security`, to run between `design.risks` and `design.task-plan`. Decide what you change so that Embabel runs it, and what you leave alone.

### Answer

You add its pack: `agents/design-security/agent.md` and `prompts/design.security.jinja`. You also add its output record, its `AgentId` in `PassSteps`' `DESIGN` list between the risks and the task plan, and the case in `PassSteps.design` that asks for that record.

You add no action and no stage. `design` already takes any `Designing` stage, and each design step returns `Designing` for the next agent in `DESIGN`. So the planner runs the new step the way it runs the others. The new step gets the same retry, and the same chapters training, once the book is regenerated.
