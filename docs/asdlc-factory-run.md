# One factory pass

A product owner sends the work `REQ-1` with a requirements text, the context `product:billing`, an owner, and a risk tier. You will follow that one pass until the board has a status you can read back, and you will see which second call continues it.

The same pass starts from `POST /api/runs`, from a message on the intake queue, or from an A2A task when `factory.a2a.enabled` is on. [IntakePump](chapters/domain/run/IntakePump.md) turns either one into a board write and one call to the [RunDriver](chapters/domain/run/RunDriver.md). A start appends the requirements text. An answer appends `prior-qa`. Blank text appends nothing, and the pass still runs. A start with no owner, and no `factory.governance.owner`, is refused before that write: the board stays empty. A start that omits the tier is stored as `low`.

## What the driver does, in order

[GraphRunDriver](chapters/adapter/graph/GraphRunDriver.md) drives one pass on a Spring AI Agent graph and returns where it stopped. [LeasedRunDriver](chapters/domain/run/LeasedRunDriver.md) runs it only in the work's turn: a pass of `REQ-1` that arrives while another one runs, on this instance or on any other that shares the board store, waits until that one stops, then resumes from the board as it stands.

1. A run already in a final status is returned as stored, and no step runs. The exception is a screen escalation whose texts have since been allowed. `running` and `waiting` are resumed by a later call. The final statuses are `completed`, `failed`, `escalated`, and `terminated`, from [RunStatus](chapters/domain/run/RunStatus.md).
2. On the first start, the owner and the tier are written once, on the `governance` slice.
3. If the kill switch is engaged, the pass is recorded `terminated` with reason `kill-switch`. No model call starts. The same check runs again before every later step. A call already inside a model finishes, and the next step does not start.
4. The first start draws the run's memory contexts and compacts the board. The status is then recorded `running`.
5. [PromptScreen](chapters/domain/run/PromptScreen.md) checks the requirements, every answer a person gave, on this board or in a context the run drew on, every note a person left with a decision, and the application survey the technical step recorded. A refusal escalates the run before any step. That path is the next lesson.
6. After every node, [HumanGate](chapters/domain/run/HumanGate.md) and then [FactoryRoute](chapters/adapter/graph/FactoryRoute.md) read the next node from the board. The gate holds the run at a request a person has not answered yet, including a critical security proposal when auto-approve is off, and the first design step waits until a person has confirmed the requirements the catalog step wrote. An assured run inserts the security checkpoints and `architecture.select` on that route. The graph runs that node's step, compacts the board after a success, and routes again. A wait becomes `waiting`, for answers or for a person's decision: the run is interrupted inside the wait's node, and the pass that finds the answer or the decision on the board resumes it there. An escalation becomes `escalated`. A step that fails becomes `failed`, or `terminated` when a budget or a deadline stopped it, or `escalated` with reason `consecutive-failures` after too many failures in a row. When the route has nothing left, the run is `completed`. [The factory graph and its checks](factory-graph.md) draws each of these checks.

## From the posted requirement to the finished project

One pass of `REQ-1` walks this chain. A wait or a send-back pauses it; the next pass continues from the board.

1. The start writes the requirements text. The screen reads it.
2. `architecture.survey` records the checkout picture.
3. An assured run reviews that picture at the baseline checkpoint. A critical proposal becomes the first later requirement, automatically or by a person. An unfixed critical finding escalates `security-blocked`.
4. `readiness` judges the requirements, waiting for answers when it must.
5. `requirements.catalog` writes the catalog requirements. A person confirms them.
6. `design.components` drafts the components and the alternatives. An assured run reviews those alternatives and runs `architecture.select`.
7. Risks, the task plan, traceability, then `architecture.design-review`.
8. An assured run reviews the approved design, then `design.technical` writes the technical design.
9. The test branch sets up the unit, writes scenarios and RED tests, and `architecture.review` reads them.
10. Delivery implements, builds, reviews the code, validates, and takes the final architecture review.
11. An assured run takes the acceptance checkpoint. A verified delivery then marks this run's requirements implemented. The run completes. The checkout holds the finished project; nothing is pushed.

Succeeded steps are not run again. A step that was failing keeps its attempt counts. That is how a `running` or `waiting` board continues after a restart, which [Retries and resume](chapters/files/features/retries-feature.md) specifies. After each node it completes, the graph keeps a checkpoint on the board's `checkpoints` slice, and the next pass resumes after that node. A waiting run's checkpoint is the node that prepared its wait, so the next pass resumes inside the wait. A board with no checkpoint, such as a run an earlier version left waiting, routes from the start and reaches the same node. A run an earlier version left waiting at a step's checkpoint resumes after that step, and the route takes it to the wait the board calls for. A final status hides the run's checkpoints, and neither the event stream nor the admin views show them.

A `waiting`, `completed`, or `escalated` pass publishes a status notice: the work id, the status, and the reason. The notice carries no requirement text. A `failed` or `terminated` pass is on the board and on `app.ai.run.status`, and it does not publish that notice. Only a `completed` pass is archived, as the board snapshot.

The pass stops itself when it crosses a limit in [application.yml](../factory-app/src/main/resources/application.yml): a step budget, 1,200,000 tokens, 30 minutes from the first start less the time the run waited for a person's decision, 3 clarification rounds, or 3 failures in a row. A limit records `terminated` with the limit's reason, except the clarification-round limit and the consecutive-failure limit, which escalate.

## What you see

`GET /api/runs/REQ-1` returns the status, the reason, the owner, the tier, and the context ids. The body never includes the requirement or the answer. The admin Runs page shows the same pass, and the run page shows the recording once the worker has stored it. `app.ai.run.status` counts the status the pass entered. `app.ai.verdict` counts each readiness verdict by its status, and `app.ai.clarification.round` counts each round that waits for answers.

## From another agent

Another agent sends the same start as an A2A message to `/a2a`, with `REQ-1` as the task's `contextId`. [WorkAgent](chapters/a2a/WorkAgent.md) hands it to the same `IntakePump`, so the pass above runs unchanged. A wait for answers comes back as `input-required`, with readiness's open questions, and the agent's reply is the answer that resumes the run. A wait for a person comes back as `input-required` too, and the person still answers on the request's page. A completed task returns the run's recorded artifacts. On a run that delivered an implementation, use [the Workflow and delivery evidence](asdlc-delivery.md#what-to-inspect) to distinguish verified delivery from a design-only completion. Any other final status fails the task, and `GET /api/runs/REQ-1` gives the reason.

## Exercise

The board for `REQ-1` already says `completed`. Someone posts `POST /api/runs` for `REQ-1` again, with a new requirements text.

Decide what the caller receives, and what must not start.

### Answer

The caller receives the stored `completed` state, and the driver runs zero steps. Design does not start again, and the new text is not judged. A screen escalation is the final status that can be driven again, and only after those texts are allowed. Any other final status stays as it was recorded.

The chapters for this pass are [RunController](chapters/admin/RunController.md), [IntakeMessage](chapters/domain/run/IntakeMessage.md), [RunStatus](chapters/domain/run/RunStatus.md), and [Intake](chapters/files/features/intake-feature.md).
