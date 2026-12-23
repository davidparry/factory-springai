# The agentic lifecycle

Two workflows run in this factory, and they do not share a thread. The factory pass judges requirements, writes them into the checkout's catalog, waits for confirmation, and designs from the confirmed requirements. Then it writes and reviews scenarios and tests that fail for the missing behavior. From that RED baseline, the factory applies a production-only change, asks an independent judge to check it, runs the affected builds and configured checks, and asks for a final architecture review. Delivery requires all of that evidence for the same change. The improvement pass judges a recording after the factory pass has stopped. A caller receives the factory status; the improvement judgment arrives separately.

```mermaid
flowchart TD
  intake[Intake HTTP or queue]
  screen[PromptScreen]
  survey[architecture.survey]
  ready[readiness]
  wait[Wait for newer prior-qa]
  catalog[requirements.catalog]
  confirm[A person confirms the catalog]
  components[design.components]
  risks[design.risks]
  plan[design.task-plan]
  trace[traceability]
  designReview[architecture.design-review]
  technical[design.technical]
  setup[tests.setup]
  scenarios[tests.scenarios]
  unit[tests.unit, a RED run]
  archReview[architecture.review]
  implement[development.implement]
  validate[development.validate]
  check[build.check]
  delivery[architecture.delivery-review]
  feedback[Pause for a person with requirement feedback]
  unverified[Unverified; no delivery]
  exhausted[Rounds exhausted; no delivery]
  complete[Complete]
  replay[ImprovementRunObserver records the pass]
  worker[ImprovementWorker leases it]
  triage[improvement.triage]
  draft[improvement.draft]
  review[improvement.review]
  pr[GitHubChangePublisher optional PR]
  intake --> screen --> survey --> ready
  ready -->|needs clarification| wait --> ready
  ready -->|READY| catalog --> confirm --> components --> risks --> plan --> trace --> designReview --> technical --> setup
  setup -->|a unit to test| scenarios --> unit --> archReview
  archReview -->|a scenario finding| scenarios
  archReview -->|test findings| unit
  setup -->|no unit to test| complete
  archReview -->|approved RED| implement --> validate --> check --> delivery
  archReview -->|no requirement to implement| complete
  archReview -->|RED evidence unavailable| unverified
  delivery -->|same candidate passes all gates| complete
  implement -->|scenario defect| scenarios
  implement -->|unit test defect| unit
  validate -->|code rework| implement
  check -->|code failure| implement
  delivery -->|architecture rework| implement
  implement -->|requirement finding| feedback
  feedback -->|revised requirements| confirm
  check -->|runner unavailable| unverified
  delivery -->|no review round left| exhausted
  complete --> replay
  unverified --> replay
  exhausted --> replay
  replay --> worker --> triage
  triage -->|pack code or configuration| draft --> review
  review -->|still rejected after one redraft| stored[Judgment stored not published]
  review -->|accepted and git.enabled| pr
```

[The factory graph and its checks](factory-graph.md) draws the whole pass at once: every node, the checks around each one, and where a person decides.

Read the lessons in this order. Each one is a pass you can follow on a running factory, and each one ends with a decision.

1. [One factory pass](asdlc-factory-run.md) takes a requirement from intake to a status you can read back.
2. [The screen and the person accountable](asdlc-screen-and-governance.md) decide whether any agent is allowed to read the text.
3. [Judging readiness](asdlc-readiness.md) is the step that either waits for a person or hands the work to design.
4. [Designing from a ready verdict](asdlc-design.md) is the fixed sequence after `READY`.
5. [Writing failing tests](asdlc-tests.md) is the branch after the technical design: the test setup, a scenario for each criterion, unit tests that fail for the missing code, and the architecture review that can send them back.
6. [Delivering a verified change](asdlc-delivery.md) takes the approved RED round through production edits, independent validation, a deterministic build, and the final design review.
7. [Asking a person](asdlc-human-review.md) explains how the factory pauses for a decision, including actionable feedback about requirements.
8. [What the next pass is allowed to remember](asdlc-memory.md) is the board, the contexts, and the propositions that survive a restart.
9. [Judging a stopped pass](asdlc-improvement.md) is triage, one draft, one review, and a pull request that stays off until you turn it on.
10. [Operating the pass](asdlc-operate.md) is where you look, and which settings change the outcome of the lessons above.
11. [Who checks the factory's assumptions](asdlc-verification.md) explains who controls each check and what completion does not prove.

The chapters under [chapters](chapters/README.md) are the reference for every type and file. They restate each source comment. These lessons are the path through those types. When a lesson and a chapter disagree, the chapter was generated from the source, and the source wins: fix the lesson.

## A pass returns before it is judged

`POST /api/runs` runs the factory pass on the caller's thread and returns the status. [ImprovementRunObserver](chapters/adapter/improvement/ImprovementRunObserver.md) has already opened a row around that pass. When the pass stops, the row is left pending and the worker is woken. The HTTP call does not stay open for triage, draft, or review. Those model calls are not factory runs, and they are not written back onto the board as another step.

A pass that recorded nothing, such as a second request for a run that was already finished, is discarded. A screen refusal is a recorded decision, so the worker still receives it.

## Exercise

You post requirements for `REQ-1`. The response says `waiting`. The Improvements page is still empty.

Decide what you are waiting for, and what you must not do with the HTTP call.

### Answer

You are waiting for a person to answer the readiness questions. The factory pass has finished. Improvement may still lease that pass, and an empty Improvements page means the worker has not stored a judgment yet. You read the judgment later. You do not hold the HTTP call open, and you do not start design, until a newer answer is on the board and a later pass stores `READY` with a cited acceptance criterion.
