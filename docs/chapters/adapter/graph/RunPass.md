# RunPass

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/RunPass.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/RunPass.java).

## The type

One pass of a run on the graph, shared by the graph's hooks, interceptors and nodes: the work's board, the contexts and start time the run keeps, the route the board calls for, and where the pass stopped.

Package-private and protected members:

- `Set<ReasonCode> SCREENED`: The screen's refusals that fail a step and escalate the run; a narrative is not a requirement, so not out-of-scope.
- `GraphRunDriver.Wiring wiring()`
- `RunBoard board()`
- `AttemptContext lastAttempt()`: The attempt the step just finished, so a node check can read its tool calls.
- `void noted(AttemptContext attempt)`
- `void checkOwner()`
- `void assure()`: Marks a new run as assured, so its route takes the security checkpoints.
- `void recordGovernance(RunRequest request)`
- `void recordApplication(RunRequest request)`: At the first start, writes the application locator when the request names one.
- `void started()`: At the first start the run draws on its memory contexts and the board is compacted.
- `Optional<ReasonCode> screen()`: The requirements, then each answer a person gave, oldest first, then each decision note, then each application survey the technical step recorded, until the screen refuses one.
- `FactoryRoute.Route route()`: The route the board called for when the run last left a node.
- `FactoryRoute.Route reroute()`: Reads the board for the route out of the node the run is leaving: to a person, or to escalate, when the `HumanGate` holds or ends the run, and where `FactoryRoute` sends it otherwise.
- `Optional<String> limitReached()`: The limit the route's step would cross by starting now: the deadline, less the time spent waiting for people, the token budget, or, for a step not tried yet, the step limit.
- `FactoryRoute.Step<?, ?> routedStep()`
- `String step(String work)`: Runs the route's step through the step runner.
- `String askAnswers(String work)`: Prepares the wait for answers to the newest verdict's questions.
- `Waiting waitingForAnswers(String work)`: What the run tells its caller as it waits for answers.
- `String askPerson(String work)`: Prepares the wait for a person: at the request this pass opened, else at the open request an earlier pass opened, else at the review the newest success is owed, which it opens.
- `Waiting waitingForPerson(String work)`: What the run tells its caller as it waits for a person.
- `Optional<HumanReply> reply(String node)`: What a person did about the wait the run's checkpoint is at, read from the board: at `ask-answers`, an answer newer than the newest verdict; at `ask-person`, a decision on the newest request, or that request's expiry.
- `String roundsExhausted(String work)`: Readiness ran out of clarification rounds: its pack's `failed` rule asks a person, whom the run then waits for, or the run escalates.
- `String escalate(String work)`: Ends the run escalated for the route's reason, or at the stop a person's request ended it with.
- `String complete(String work)`: Commits verified delivery to the catalog and adds the run to its memory contexts.
- `boolean holding()`: Whether the pass keeps a wait, so the step it just left asked a person rather than succeeding.
- `HumanGate.Stop held()`
- `void finish(HumanGate.Stop stop)`: Records where the pass stopped, with the memory job a final status calls for, archives a completed run, and publishes the status notice, with the questions of a clarification round this pass started.
- `RunResult result()`
- `static HumanGate.Stop stopped(RunStatus status, String reason, String step)`

## Training

1. What is `RunPass` responsible for?
2. Which package-private or protected methods does `RunPass` declare?
3. Which project types use `RunPass`?

### Answers

1. One pass of a run on the graph, shared by the graph's hooks, interceptors and nodes: the work's board, the contexts and start time the run keeps, the route the board calls for, and where the pass stopped.
2. `wiring`, `board`, `lastAttempt`, `noted`, `checkOwner`, `assure`, `recordGovernance`, `recordApplication`, `started`, `screen`, `route`, `reroute`, `limitReached`, `routedStep`, `step`, `askAnswers`, `waitingForAnswers`, `askPerson`, `waitingForPerson`, `reply`, `roundsExhausted`, `escalate`, `complete`, `holding`, `held`, `finish`, `result`, `stopped`.
3. [DeliverySteps](DeliverySteps.md), [DesignReviewStep](DesignReviewStep.md), [FactoryGraph](FactoryGraph.md), [GraphRunDriver](GraphRunDriver.md), [PassInterceptors](PassInterceptors.md), [RunLifecycleHook](RunLifecycleHook.md), [ScreenHook](ScreenHook.md), [SurveySteps](SurveySteps.md) and 1 more.
