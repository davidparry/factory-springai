# A run is an Embabel process

`REQ-1` is posted once, waits for an answer, is answered, and is read back many times. Each of those calls finds the same Embabel process. This lesson covers:
- the platform that holds it;
- the options it is started with;
- the id it is found by;
- the limits that stop it;
- the status it reports.

## Starting the process

[EmbabelRuns](chapters/adapter/pass/EmbabelRuns.md) asks the `AgentPlatform` for the process `REQ-1`. On the first start there is none, so it creates one with `createAgentProcess`, on the `factory-pass` agent, with these `ProcessOptions`:

- a tool-call context holding `work: REQ-1`;
- the run's `Budget`: 40 actions, 600,000 tokens and 20 US dollars;
- one more early-termination policy, `EarlyTerminationPolicy.firstOf` the budget's own policy and the two of [PassLimits](chapters/adapter/pass/PassLimits.md);
- the run's first context, `product:billing`, as the process's context id;
- the owner, as Embabel `Identities` around a [RunOwner](chapters/adapter/pass/RunOwner.md), Embabel's `User`.

The requirements are bound to the process with `bind(IoBinding.DEFAULT_BINDING, ...)` rather than passed to `createAgentProcess`, which binds without an event, so the board events would miss them. Then the [RunStart](chapters/adapter/pass/RunStart.md) and the `RunGovernance` go on the blackboard, and every context after the first copies itself in with `Context.populate`. Blank requirements put `Escalated("no-requirements")` on the blackboard, so the first action the planner can run is that goal.

`run()` then carries the process on the caller's thread until it reaches a goal, waits or stops, and [RunStates](chapters/adapter/pass/RunStates.md) reads the result off the process.

## The process id is the work id

The platform names each new process with its `AgentProcessIdGenerator`. [WorkIdProcessIds](chapters/adapter/pass/WorkIdProcessIds.md) reads `work` from the options' tool-call context. So `REQ-1`'s process id is `REQ-1`, and a process started without one gets a random id, as Embabel's own generator gives. Everything finds the run by its work:
- `getAgentProcess("REQ-1")`;
- the snapshot store, which saves under the process id;
- the board tool;
- the API.

## A second call

When the process exists, `EmbabelRuns` decides by its state:

- A run the screen escalated, for `prompt-injection`, `harmful-request`, `out-of-scope` or `screen-unavailable`, starts over. It gets a new process under the same id, on a fresh `InMemoryBlackboard` holding everything the old one held except its stages and its outcome, and back at `Screening(1)`. A copy would remember the goal the run reached.
- A run that is `NOT_STARTED` or `RUNNING`, or one waiting on a person whose request has a decision or has expired, runs again from where it stands.
- Every other run is returned as it stands, and no action runs.

[RunLocks](chapters/adapter/pass/RunLocks.md) serialises one node's calls for a work. Across nodes, the snapshot store's versioned save refuses the second writer.

## What stops a process

Embabel checks a process's early-termination policies before each action:

- The `Budget` holds 40 actions, 600,000 tokens and 20 US dollars (`factory.runs.max-actions`, `max-tokens` and `max-cost`). When one is spent, Embabel's `MaxActionsEarlyTerminationPolicy`, `MaxTokensEarlyTerminationPolicy` or `MaxCostEarlyTerminationPolicy` stops the process. `RunStates.stopReason` reads those as `step-limit`, `token-budget` and `cost-budget`.
- `PassLimits` adds two policies named after their reason codes. One is the kill switch, `kill-switch`. The other is the run's deadline, `run-deadline`: 30 minutes from the run's start, less the time it waited for people's decisions.

A process one of them stops is `TERMINATED`, with the `EarlyTermination` that stopped it as its failure. Each step also checks `PassLimits` before its model call and returns `Stopped` when one is reached. That second check exists because a process restored from its snapshot keeps only its budget's policies.

## What a process's status means

`RunStates` maps Embabel's `AgentProcessStatusCode` onto the run's [RunStatus](chapters/domain/run/RunStatus.md):

- `NOT_STARTED` and `RUNNING` are `running`.
- `WAITING` and `PAUSED` are `waiting`. The reason is what it waits on: `awaiting-answers`, or the person's request's reason.
- `COMPLETED` is the goal's `Outcome`: `completed`, `escalated`, `failed` or `terminated`.
- `STUCK` is `escalated` with `no-next-step`, because the planner found no action to run and no goal.
- `KILLED` is `terminated` with `kill-switch`.
- `TERMINATED` is `terminated` with the limit's reason.
- `FAILED` is `failed`, with the reason [StepFailures](chapters/adapter/pass/StepFailures.md) reads from the error.

## What you see

`GET /api/runs/REQ-1` returns the status and the reason that `RunStates` read, the owner, the tier and the context ids. The admin work page adds the tokens the process has spent, which Embabel counts across its model calls.

## Training

1. How does `GET /api/runs/REQ-1` find the run's process?
2. Which pieces stop a run after 40 actions, and after 30 minutes?
3. A process reports `STUCK`. What does the run say?

### Answers

1. `WorkIdProcessIds` made the work id the process id when the run started, so `EmbabelRuns` asks the `AgentPlatform` for `getAgentProcess("REQ-1")`. When the process is not in memory, it is restored from its snapshot.
2. Embabel's `Budget` stops it after 40 actions, as `MaxActionsEarlyTerminationPolicy`, read as `step-limit`. `PassLimits`' deadline policy stops it after 30 minutes, less the time spent waiting for decisions, as `run-deadline`. Each step checks the deadline again.
3. `escalated`, with `no-next-step`: the planner found no action it could run and no goal.

## Exercise

`REQ-1` waited for a person's decision for two hours, the decision came, and the run resumed from its snapshot on another node. Ten minutes later it is still designing. Decide whether its deadline has passed, and which piece decides.

### Answer

It has not. The deadline counts from the run's start but leaves out the time the run waited for people's decisions, and the two hours are that time. The process restored from its snapshot kept only its budget's policies. So the piece that decides is the step's own check: `PassLimits.reached` at the start of each try. It subtracts every request's wait, from the `HumanRequest`s and `HumanDecision`s on the blackboard. Time spent waiting for answers to readiness questions is not subtracted.
