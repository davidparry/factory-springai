# The agentic lifecycle

Two workflows run in this factory, and they do not share a thread. The factory pass starts when a caller posts a requirements text. It screens that text, surveys the checkout, and on an assured run reviews security at baseline. It judges readiness, writes the catalog requirements, waits for a person to confirm them, and designs from the confirmed catalog. An assured run, which is the shipped default, also reviews the first draft's alternatives, selects one, reviews the approved design, and later reviews the applied code and the finished run. A critical security proposal becomes the first later requirement: automatically when both auto-approve flags are true, or by a person when either is off. Then the pass writes and reviews scenarios and tests that fail for the missing behavior. From that RED baseline, the factory applies a production-only change, runs the affected builds, reviews the applied code, asks an independent judge to check the change, and asks for a final architecture review. An assured run then takes the acceptance checkpoint. Only a completed verified delivery marks this run's requirements implemented. The finished change stays in the run's checkout; completion does not push or merge it. The improvement pass judges a recording after the factory pass has stopped. A caller receives the factory status; the improvement judgment arrives separately.

```mermaid
flowchart TD
  intake[A caller posts the requirements text]
  screen[PromptScreen]
  survey[architecture.survey]
  baseline[security.review baseline]
  ready[readiness]
  wait[Wait for newer prior-qa]
  catalog[requirements.catalog writes the catalog]
  confirm[A person confirms the catalog]
  components[design.components]
  alternatives[security.review alternatives]
  select[architecture.select]
  risks[design.risks]
  plan[design.task-plan]
  trace[traceability]
  designReview[architecture.design-review]
  designSec[security.review design]
  technical[design.technical]
  setup[tests.setup]
  scenarios[tests.scenarios]
  unit[tests.unit, a RED run]
  archReview[architecture.review]
  implement[development.implement]
  check[build.check]
  codeSec[security.review code]
  validate[development.validate]
  delivery[architecture.delivery-review]
  acceptance[security.review acceptance]
  marked[Mark verified requirements implemented]
  proposal[Wait for a person: security-proposal]
  feedback[Pause for a person with requirement feedback]
  unverified[Unverified; no delivery]
  exhausted[Rounds exhausted; no delivery]
  complete[Complete: the checkout holds the finished project]
  replay[ImprovementRunObserver records the pass]
  worker[ImprovementWorker leases it]
  triage[improvement.triage]
  draft[improvement.draft]
  review[improvement.review]
  pr[GitHubChangePublisher optional PR]
  intake --> screen --> survey --> baseline --> ready
  ready -->|needs clarification| wait --> ready
  ready -->|READY| catalog --> confirm --> components --> alternatives --> select --> risks --> plan --> trace --> designReview
  designReview -->|a component finding| components
  designReview -->|task findings only| plan
  designReview -->|approved| designSec --> technical --> setup
  setup -->|a unit to test| scenarios --> unit --> archReview
  archReview -->|a scenario finding| scenarios
  archReview -->|test findings| unit
  setup -->|no unit to test| acceptance -->|"no verified delivery"| complete
  archReview -->|approved RED| implement --> check --> codeSec --> validate --> delivery --> acceptance --> marked --> complete
  archReview -->|no requirement to implement| acceptance -->|"no verified delivery"| complete
  archReview -->|RED evidence unavailable| unverified
  delivery -->|same candidate passes all gates| acceptance --> marked --> complete
  baseline -->|critical proposal, auto-approve off| proposal
  alternatives -->|critical proposal, auto-approve off| proposal
  designSec -->|critical proposal, auto-approve off| proposal
  codeSec -->|critical proposal, auto-approve off| proposal
  acceptance -->|critical proposal, auto-approve off| proposal
  proposal -->|baseline proposal approved| ready
  proposal -->|alternatives proposal approved| select
  proposal -->|design proposal approved| technical
  proposal -->|code proposal approved| validate
  proposal -->|acceptance proposal approved, verified delivery| marked
  proposal -->|acceptance proposal approved, nothing to implement| complete
  baseline -->|unfixed or repeated critical finding| blocked[Escalate: security-blocked]
  alternatives -->|unfixed or repeated critical finding| blocked
  designSec -->|unfixed or repeated critical finding| blocked
  codeSec -->|unfixed or repeated critical finding| blocked
  acceptance -->|unfixed or repeated critical finding| blocked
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

## From the first requirement to the finished project

An assured run, the shipped default, walks this order. A later lesson takes one stretch of it.

1. A caller posts the requirements text on `POST /api/runs`, the intake queue, or A2A. The board holds that text.
2. The screen reads it. A refusal escalates before any step.
3. `architecture.survey` records a picture of the checkout.
4. `security.review` at baseline reads that picture. A critical proposal waits as `security-proposal` when auto-approve is off. An unfixed critical finding escalates `security-blocked`.
5. `readiness` judges the requirements. Clarification waits for a newer `prior-qa` answer.
6. `requirements.catalog` creates the checkout requirements. The factory writes them as `automatic`.
7. A person confirms the catalog. Only that confirmation sends `by: user`.
8. `design.components` drafts the components and, on an assured run, the alternatives.
9. `security.review` at alternatives, then `architecture.select`. Later design steps use the chosen draft.
10. `design.risks`, `design.task-plan`, `traceability`.
11. `architecture.design-review`. A component finding sends the next round back to the components; task findings send it back to the task plan.
12. `security.review` at design, then `design.technical`, which writes the technical design and the technical requirements.
13. `tests.setup`. With no unit to test, an assured run takes acceptance and completes.
14. With a unit to test: `tests.scenarios`, `tests.unit` until the new tests fail for the missing code, then `architecture.review`.
15. `development.implement`, `build.check`, `security.review` at code, `development.validate`, `architecture.delivery-review`.
16. `security.review` at acceptance. Then the factory marks this run's verified requirements implemented and completes. The checkout holds the finished project.

[The factory graph and its checks](factory-graph.md) draws the whole pass at once: every node, the checks around each one, and where a person decides.

Read the lessons in this order. Each one is a pass you can follow on a running factory, and each one ends with a decision.

1. [One factory pass](asdlc-factory-run.md) takes a requirement from intake to a status you can read back.
2. [The screen and the person accountable](asdlc-screen-and-governance.md) decide whether any agent is allowed to read the text.
3. [Judging readiness](asdlc-readiness.md) is the step that either waits for a person or hands the work to the catalog.
4. [Designing from a ready verdict](asdlc-design.md) writes the catalog, waits for confirmation, and then runs the design sequence.
5. [Writing failing tests](asdlc-tests.md) is the branch after the technical design: the test setup, a scenario for each criterion, unit tests that fail for the missing code, and the architecture review that can send them back.
6. [Delivering a verified change](asdlc-delivery.md) takes the approved RED round through production edits, a deterministic build, the code security checkpoint, independent validation, the final design review, and the acceptance checkpoint. A verified delivery then marks this run's requirements implemented when the run completes.
7. [Asking a person](asdlc-human-review.md) explains how the factory pauses for a decision, including actionable feedback about requirements.
8. [What the next pass is allowed to remember](asdlc-memory.md) is the board, the contexts, and the propositions that survive a restart.
9. [Judging a stopped pass](asdlc-improvement.md) is triage, one draft, one review, and a pull request that stays off until you turn it on.
10. [Operating the pass](asdlc-operate.md) is where you look, and which settings change the outcome of the lessons above.
11. [Who checks the factory's assumptions](asdlc-verification.md) explains who controls each check and what completion does not prove.

The chapters under [chapters](chapters/README.md) are the reference for every type and file. They restate each source comment. These lessons are the path through those types. When a lesson and the source disagree, the source wins: fix the lesson. A generated chapter follows the source comment, which can lag the method the run actually calls.

## A pass returns before it is judged

`POST /api/runs` runs the factory pass on the caller's thread and returns the status. [ImprovementRunObserver](chapters/adapter/improvement/ImprovementRunObserver.md) has already opened a row around that pass. When the pass stops, the row is left pending and the worker is woken. The HTTP call does not stay open for triage, draft, or review. Those model calls are not factory runs, and they are not written back onto the board as another step.

A pass that recorded nothing, such as a second request for a run that was already finished, is discarded. A screen refusal is a recorded decision, so the worker still receives it.

## Exercise

You post requirements for `REQ-1`. The response says `waiting`. The Improvements page is still empty.

Decide what you are waiting for, and what you must not do with the HTTP call.

### Answer

You are waiting for a person to answer the readiness questions. The factory pass has finished. Improvement may still lease that pass, and an empty Improvements page means the worker has not stored a judgment yet. You read the judgment later. You do not hold the HTTP call open, and you do not start design, until a newer answer is on the board and a later pass stores `READY` with a cited acceptance criterion.
