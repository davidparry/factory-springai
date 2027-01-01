# The factory graph and its checks

This page draws the factory as the code runs it: every node of the run graph, every decision the route makes, every check on an agent's answer, and every place a person decides. The picture below is the whole run on one page. The sections after it take one part at a time, and each picture names the class that makes the decision. When a picture here and the source disagree, the source wins. A generated chapter restates the source comment; `FactoryRoute.next` is the route a run takes.

[![The factory graph: where a pass comes from, the checks around every node, the route, each step and its guard, where a person decides, and the improvement pass that judges a stopped run](site/assets/factory-graph.svg)](site/assets/factory-graph.svg ":ignore")

Select the picture to open it at full size. Read it from the top. A start or an answer waits for its work's turn, reaches [GraphRunDriver](chapters/adapter/graph/GraphRunDriver.md), the pass's hooks screen the text, and the walker moves through [FactoryGraph](chapters/adapter/graph/FactoryGraph.md) one node at a time. Before every node, the kill switch and the run's limits may stop it. After every node, [HumanGate](chapters/domain/run/HumanGate.md) and then [FactoryRoute](chapters/adapter/graph/FactoryRoute.md) read the board and name the next one, which is a person's wait while a request is open or a review is owed. A pass ends `completed`, `waiting`, `failed`, `escalated` or `terminated`. The improvement pass judges its recording afterwards, off the run.

## From the first requirement to the finished project

A start writes the requirements text. The screen reads it. `architecture.survey` records the checkout. An assured run reviews that picture at baseline. A critical proposal waits as `security-proposal` when auto-approve is off; an unfixed critical finding escalates `security-blocked`. `readiness` judges the requirements. `requirements.catalog` writes the catalog, and a person confirms it. `design.components` drafts the components and the alternatives. An assured run reviews those alternatives and runs `architecture.select`. Risks, the task plan, traceability and `architecture.design-review` follow. An assured run reviews the approved design, then `design.technical` writes the technical design. `tests.setup` runs. With no unit to test, an assured run takes acceptance and completes. With a unit to test, scenarios, RED unit tests and `architecture.review` follow. Delivery implements, builds, reviews the code, validates and takes the delivery review. An assured run then takes acceptance. A completed verified delivery marks this run's requirements implemented. The checkout holds the finished project.

## Where a pass comes from

Four callers start or answer a run, and a person's decision or a screen override drives it again. Every start and answer goes through [IntakePump](chapters/domain/run/IntakePump.md), which refuses a reserved work id, and a start with no owner when the deployment names none, before anything is written.

```mermaid
flowchart TD
  subgraph callers [Starts and answers]
    runsApi["POST /api/runs,<br/>or an answer to a run"]
    sessionsApi["The admin sessions API,<br/>with a client id"]
    eventsApi["POST /api/intake/events,<br/>POST /api/intake/alertmanager"]
    a2aApi["An A2A message on /a2a"]
  end
  runsApi --> runToken{"factory.runs.token"}
  eventsApi --> runToken
  a2aApi --> runToken
  sessionsApi --> adminToken{"factory.admin.token"}
  runToken -->|"/api/intake"| checkAll{{"IntakePump.check passes<br/>for every delivery?"}}
  checkAll -->|no| refusedAll["400 with the reason.<br/>Nothing is queued."]
  checkAll -->|yes| seen{"IntakeInbox:<br/>taken before?"}
  seen -->|yes| duplicate["202, listed as a duplicate"]
  seen -->|no| inbox[("Payload and key saved<br/>to the board, 202")]
  inbox --> inboxWorker["Inbox worker takes the work's turn,<br/>applies the text once, and retries on failure"]
  broker[("Direct broker intake")] --> poller["IntakePoller takes each message"]
  runToken -->|"/a2a"| workAgent["WorkAgent: the first message starts the run.<br/>A reply is an answer only while<br/>the run waits for answers."]
  adminToken --> bound{{"The work is bound to<br/>another client id?"}}
  bound -->|yes| refusedSession["Refused"]
  bound -->|no| check
  runToken -->|"/api/runs"| check
  poller --> check
  workAgent --> check
  check{{"IntakePump.check: a reserved work id,<br/>or a start with no owner and<br/>no factory.governance.owner?"}}
  check -->|yes| refused["Refused before any write"]
  check -->|no| accept["IntakePump.accept: a start appends the<br/>requirements and keeps the tier, low when left out.<br/>An answer appends prior-qa."]
  accept --> turn["LeasedRunDriver takes the work's turn and publishes<br/>a fence; only the current owner can commit pass writes"]
  inboxWorker --> turn
  turn --> driver(["GraphRunDriver.run: one pass"])
  subgraph again [A run driven again]
    hitlPage["The request page,<br/>HitlController"]
    adminAnswer["The admin work page,<br/>HumanRequestController"]
    screenOverride["POST /api/admin/screen-overrides"]
  end
  hitlPage --> desk{{"The answer fits the request's form,<br/>and HumanDesk records it: open,<br/>unexpired, the first for its key?"}}
  adminAnswer --> desk
  desk -->|no| deskRefused["Refused, and the run<br/>stays where it is"]
  desk -->|yes| resume["Decision and resume intent saved together"]
  resume --> turn
  screenOverride --> allowed["ScreenOverride allows each text the screen<br/>still refuses, and records a<br/>ScreenAllowance on the board"]
  allowed --> turn
```

The chapters are [RunController](chapters/admin/RunController.md), [SessionController](chapters/admin/SessionController.md), [IntakeController](chapters/intake/IntakeController.md), [WorkAgent](chapters/a2a/WorkAgent.md), [HitlController](chapters/hitl/HitlController.md), [HumanRequestController](chapters/admin/HumanRequestController.md) and [ScreenOverride](chapters/domain/run/ScreenOverride.md). [One factory pass](asdlc-factory-run.md) follows the same path as a lesson.

Passes of one work take turns on every instance that shares the board store. [LeasedRunDriver](chapters/domain/run/LeasedRunDriver.md) runs each pass under the work's turn, which [BoardPassLocks](chapters/adapter/memory/BoardPassLocks.md) keeps as a lease on a board reserved for the work: threads of one instance first take turns on a local lock, a waiter reads the board again every 50 ms, and the holder renews its lease every third of `factory.runs.lease`, 30 seconds by default. A lease the holder's instance stopped renewing frees itself when it runs out. One that ran out while its pass still worked, and that another instance then took, is logged as a warning and not fenced, so those two passes may overlap.

## One pass

A pass is one walk of the graph. Two hooks run when it starts, and three interceptors wrap every node. A run that waits for answers or for a person is interrupted inside an `AgentNodes.interrupt` node, and the pass that finds the person's reply on the board resumes it there.

```mermaid
flowchart TD
  driver(["GraphRunDriver.run"]) --> observers["The run observers wrap the pass.<br/>ImprovementRunObserver records it for improvement."]
  observers --> stored{"The board holds<br/>a final status?"}
  stored -->|"yes, and not a screen escalation"| asStored["The stored state is returned.<br/>No step runs."]
  stored -->|"no, or a screen escalation"| firstStart["A first start writes the owner,<br/>the risk tier and the application, once"]
  firstStart --> killSwitch{"The kill switch<br/>is engaged?"}
  killSwitch -->|yes| killed["terminated: kill-switch"]
  killSwitch -->|no| replied{{"The last checkpoint is ask-answers or ask-person,<br/>and the board holds the answer, the decision<br/>on the newest request, or its expiry?"}}
  replied -->|yes| resumed["GraphAgent.resumeResult: the run resumes<br/>inside the wait with that HumanReply"]
  replied -->|no| walker["GraphAgent.result walks FactoryGraph,<br/>after the last checkpoint or from the start"]
  resumed --> lifecycle
  walker --> lifecycle["RunLifecycleHook: a first start draws the<br/>memory contexts and compacts the board.<br/>The run is recorded running."]
  lifecycle --> screenHook{{"ScreenHook: the screen passes the<br/>requirements, a person's answers, the<br/>decision notes and the application survey?"}}
  screenHook -->|no| screened["escalated: prompt-injection, harmful-request,<br/>out-of-scope or screen-unavailable"]
  screenHook -->|yes| nodes["Nodes run, each inside the<br/>checks in the next picture"]
  nodes -->|"the route reaches complete"| completed["completed"]
  nodes -->|"a wait node interrupts the run"| waiting["waiting"]
  nodes -->|"a node stops the run"| stopped["failed, escalated or terminated"]
  killed --> finish
  screened --> finish
  completed --> finish
  waiting --> finish
  stopped --> finish
  finish["RunPass.finish records the state. completed is archived.<br/>waiting, completed and escalated publish a status notice.<br/>A request this pass opened goes to its inboxes."]
  finish --> isFinal{"A final status?"}
  isFinal -->|yes| deleted["The checkpoint is deleted"]
  isFinal -->|"no, waiting"| kept["The checkpoint of the node that prepared<br/>the wait stays for the next pass"]
```

The screen reads the answers a memory context brought in from earlier runs as a person's. A screen escalation is the one final status a later pass drives again, so a text a reviewer has since allowed can go on. The chapters are [RunLifecycleHook](chapters/adapter/graph/RunLifecycleHook.md), [ScreenHook](chapters/adapter/graph/ScreenHook.md), [PromptScreen](chapters/domain/run/PromptScreen.md), [RunPass](chapters/adapter/graph/RunPass.md) and [BoardCheckpointStore](chapters/adapter/graph/BoardCheckpointStore.md).

### Around every node

[PassInterceptors](chapters/adapter/graph/PassInterceptors.md) wrap each node, from the outermost in. None of them asks a person: the route does, after the node, as the next section draws.

```mermaid
flowchart TD
  enter(["The walker enters a node"]) --> killCheck{"KillSwitch:<br/>engaged?"}
  killCheck -->|yes| killStop["terminated:<br/>kill-switch"]
  killCheck -->|no| limits{{"StepLimits, on step nodes:<br/>the deadline, the tokens,<br/>the step count"}}
  limits -->|crossed| limitStop["terminated: run-deadline,<br/>token-budget or step-limit"]
  limits -->|within| node["The node runs"]
  node -->|"a wait node, with no reply"| interrupted["The run is interrupted, waiting.<br/>No checkpoint is saved for the wait."]
  node -->|"a step succeeds"| compaction["Compaction compacts the board"]
  node -->|"any other node, or a step<br/>that asked a person"| checkpoint
  compaction --> checkpoint["CheckpointFeature saves a checkpoint"]
  checkpoint --> route(["The first edge reads the route:<br/>HumanGate.hold, then FactoryRoute.next"])
```

The deadline counts from the run's first start and leaves out the time a person's request kept the run waiting. It still counts the time spent waiting for clarification answers. The step limit applies to a step that has not been tried yet. The walker stops a run at 10,000 nodes (`GraphWalker.MAX_ITERATIONS`), counted over every pass, because the count is checkpointed.

## The route after every node

[HumanGate](chapters/domain/run/HumanGate.md) and then [FactoryRoute](chapters/adapter/graph/FactoryRoute.md) read the board alone, so a pass resumed after any node, or with no checkpoint, goes where the board says. They decide in this order:

```mermaid
flowchart TD
  reroute(["RunPass.reroute asks HumanGate.hold,<br/>then reads FactoryRoute.next, from the board"]) --> newestRequest{"HumanGate.hold:<br/>the newest request"}
  newestRequest -->|"open"| awaitPerson["await-person: awaiting-approval<br/>or awaiting-decision"]
  newestRequest -->|"open past its expiry"| expiredRequest["escalate: escalated,<br/>decision-expired"]
  newestRequest -->|"a person rejected it"| rejectedRequest["escalate: failed,<br/>rejected-by-person"]
  newestRequest -->|"the newest success is owed a review"| owedReview["await-person: ask-person opens the review.<br/>Sent back max-reruns times already:<br/>escalated, reruns-exhausted"]
  newestRequest -->|"decided, or none"| hasRequirements{"Requirements<br/>on the board?"}
  hasRequirements -->|no| noRequirements["escalate: no-requirements"]
  hasRequirements -->|yes| surveyed{"architecture.survey<br/>has succeeded?"}
  surveyed -->|no| stillWaiting{{"The newest verdict needs clarification,<br/>and its rounds are spent<br/>or no answer came after it?"}}
  stillWaiting -->|yes| rounds
  stillWaiting -->|no| runSurvey["architecture.survey"]
  surveyed -->|yes| baseline{"Assured, and the baseline<br/>checkpoint not passed?"}
  baseline -->|yes| runBaseline["security.review at baseline"]
  baseline -->|no| anyVerdict{"A readiness verdict<br/>on the board?"}
  anyVerdict -->|no| roundOne["readiness, round 1"]
  anyVerdict -->|yes| newest{"The newest<br/>verdict's status"}
  newest -->|none| unknownVerdict["escalate: unknown-verdict"]
  newest -->|NEEDS_CLARIFICATION| rounds{{"The verdicts reach<br/>max-clarification-rounds?"}}
  rounds -->|yes| exhausted["rounds-exhausted:<br/>clarification-rounds"]
  rounds -->|no| answered{{"A prior-qa entry<br/>newer than the verdict?"}}
  answered -->|no| awaitAnswers["await-answers: awaiting-answers"]
  answered -->|yes| nextRound["readiness, the next round"]
  newest -->|READY| catalogStep{"requirements.catalog<br/>has succeeded?"}
  catalogStep -->|no| runCatalog["requirements.catalog"]
  catalogStep -->|yes| confirmed{"A person confirmed<br/>the catalog?"}
  confirmed -->|no| awaitPersonConfirm["await-person: catalog confirm"]
  confirmed -->|yes| componentsStep{"design.components<br/>round 1 has succeeded?"}
  componentsStep -->|no| runComponents["design.components"]
  componentsStep -->|yes| selecting{"Assured, and alternatives<br/>or architecture.select<br/>not finished?"}
  selecting -->|yes| runSelect["security.review at alternatives,<br/>then architecture.select"]
  selecting -->|no| restChain["The first of design.risks,<br/>design.task-plan and traceability<br/>with no success"]
  restChain -->|"those three have succeeded"| designReviewed{"The design review<br/>of the newest round"}
  designReviewed -->|"none yet, or it asks for changes<br/>with a round left"| designChain["In the round it opens, the first with no success of<br/>design.components, after a component finding,<br/>design.task-plan, traceability and<br/>architecture.design-review"]
  designReviewed -->|approved| designGate{"Assured, and the design<br/>checkpoint not passed?"}
  designGate -->|yes| runDesignSec["security.review at design"]
  designGate -->|no| technicalChain["The first of design.technical<br/>and tests.setup with no success"]
  designReviewed -->|"asks for changes, on the last round<br/>of max-design-review-rounds or marked final"| designApproved{{"A person approved<br/>that review?"}}
  designApproved -->|yes| designGate
  designApproved -->|no| designExhausted["rounds-exhausted:<br/>design-review-rounds"]
  technicalChain -->|"both have succeeded"| testable{{"The newest project facts name<br/>a unit the factory tests?"}}
  testable -->|no| acceptanceGate["Assured: security.review at acceptance,<br/>then complete"]
  testable -->|yes| reviewed{"The test review<br/>of the newest round"}
  reviewed -->|approved| hasDelivery
  reviewed -->|"asks for changes, on the last round<br/>of max-review-rounds or marked final"| finalApproved{{"A person approved<br/>that review?"}}
  finalApproved -->|yes| hasDelivery
  finalApproved -->|no| reviewExhausted["rounds-exhausted:<br/>review-rounds"]
  reviewed -->|"none yet, or it asks for changes<br/>with a round left"| testChain["In the round it opens, the first with no success of<br/>tests.scenarios, in round 1 or after a scenario finding,<br/>tests.unit and architecture.review"]
  hasDelivery{"Requirements to implement?"} -->|no| acceptanceGate
  hasDelivery -->|yes| deliveryChain["Delivery: implementation, build,<br/>code checkpoint, validation,<br/>final architecture review, acceptance.<br/>complete then marks a verified delivery"]
```

An assured run reviews the survey at the baseline checkpoint before readiness. Readiness reads the survey's picture ahead of the requirements, and the client id and its repositories as a header. After the first component draft, an assured run reviews the alternatives and runs `architecture.select`; later design steps use the chosen draft. After an approved design review, an assured run reviews the design checkpoint before the technical design. The catalog and design steps read the same picture and requirements, and the task plan, traceability, the design review and the technical design also read the newest component draft. `architecture.design-review` also reads the risks and the newest task plan, and approves without its model when this run wrote no requirement in a checkout, since there is no code for the design to fit. A round it sends back starts at `design.components` when a finding is about a component, and at `design.task-plan` otherwise, and the risks are not drafted again. Each step of that round is given its earlier output and the findings about it as notes, and the next review all of them. The technical design is told every finding of every round, each marked as changed by the round after it or let stand by a person. The testing steps read the requirements, and the factory adds the newest project facts. `tests.setup` chooses its recipes from those alone, on the judge. `tests.scenarios` and `tests.unit` also read the technical design and the requirements this run wrote, and `tests.unit` the newest scenario draft. `architecture.review` reads the newest scenario draft and unit tests, and the factory adds an outline of the code they touch from the spec server. A round the review sends back starts at `tests.scenarios` when a finding is about a scenario, and at `tests.unit` otherwise. Before each step of that round runs, the factory takes back what the rounds it replaces wrote, newest first, and gives the step the findings about it as notes. A success a person sent back with `proceed` or `needs-info` does not count, so the route runs that step again.

Each wait is two nodes. The route names `await-answers` or `await-person`, and the walker enters `ask-answers` or `ask-person`, which keeps the wait's stop. `CheckpointFeature` saves its checkpoint, and the walker goes on over an edge with no condition into the wait itself, an `AgentNodes.interrupt` node that interrupts the run. A later pass that finds the reply on the board resumes the run inside the wait with `resumeResult`: the answer, the decision on the newest request, or its expiry, as a `HumanReply`. The wait returns it, and its edges read the route again from the board: an answer leads to the next readiness round, an approval on to the next step, a send-back to the same step again, and a rejection or an expiry to `escalate`. A pass that finds no reply resumes from the checkpoint and interrupts again inside the wait, without a second clarification round or request. Spring AI Agent tests the edges out of a resumed node again, so the preparing node's single edge is what brings every resume back into its wait.

These are the moves the route can make between nodes. A dotted move is a later pass, after an answer arrives.

```mermaid
flowchart TD
  startNode(["start"]) -->|"no requirements"| escalate["escalate"]
  startNode -->|"requirements posted"| survey["architecture.survey"]
  survey -->|"a checkout refused"| awaitAnswers["await-answers"]
  survey -->|"picture recorded"| baseline["security.review baseline"]
  baseline --> readiness["readiness"]
  baseline -->|"critical proposal, auto-approve off"| awaitPerson
  readiness -->|NEEDS_CLARIFICATION| awaitAnswers
  readiness -->|"rounds spent"| roundsExhausted["rounds-exhausted"]
  readiness -->|"no status"| escalate
  awaitAnswers -.->|"an answer, and the survey never succeeded"| survey
  awaitAnswers -.->|"an answer"| readiness
  readiness -->|READY| catalog["requirements.catalog"]
  catalog -->|"a checkout refused, or the spec file changed"| awaitAnswers
  catalog --> confirmCatalog["Catalog confirmation"] --> components["design.components"]
  components --> alternatives["security.review alternatives"]
  alternatives --> select["architecture.select"]
  alternatives -->|"critical proposal, auto-approve off"| awaitPerson
  select --> risks["design.risks"]
  risks --> taskPlan["design.task-plan"]
  taskPlan --> traceability["traceability"]
  traceability --> designReview["architecture.design-review"]
  designReview -->|approved| designSec["security.review design"]
  designSec --> technical["design.technical"]
  designSec -->|"critical proposal, auto-approve off"| awaitPerson
  designReview -->|"a component finding"| components
  designReview -->|"task findings only"| taskPlan
  designReview -->|"rounds spent"| roundsExhausted
  components -->|"later rounds"| taskPlan
  technical --> testsSetup["tests.setup"]
  testsSetup -->|"no unit to test"| acceptance["security.review acceptance"]
  acceptance -->|"critical proposal, auto-approve off"| awaitPerson
  acceptance -->|"no unit to test, or nothing to implement"| completeNode(["complete"])
  testsSetup -->|"a unit to test"| testsScenarios["tests.scenarios"]
  testsScenarios --> testsUnit["tests.unit"]
  testsUnit --> review["architecture.review"]
  review -->|"no requirement to implement"| acceptance
  review -->|"a scenario finding"| testsScenarios
  review -->|"code findings"| testsUnit
  review -->|"rounds spent"| roundsExhausted
  review -->|"tests approved"| implement["development.implement"]
  review -->|"RED evidence unavailable"| escalate
  implement --> buildCheck["build.check"]
  buildCheck -->|"fresh GREEN"| codeSec["security.review code"]
  codeSec --> validateDelivery["development.validate"]
  codeSec -->|"critical proposal, auto-approve off"| awaitPerson
  validateDelivery -->|accepted| deliveryReview["architecture.delivery-review"]
  deliveryReview -->|"same candidate approved"| acceptance
  acceptance -->|"verified delivery completed"| marked["Mark verified requirements implemented"]
  marked --> completeNode
  implement -->|"scenario defect"| testsScenarios
  implement -->|"unit test defect"| testsUnit
  validateDelivery -->|"code rework"| implement
  buildCheck -->|"build or test failure"| implement
  deliveryReview -->|"architecture rework"| implement
  buildCheck -->|"verification unavailable"| escalate
  implement -->|"no round left"| roundsExhausted
  validateDelivery -->|"no round left"| roundsExhausted
  buildCheck -->|"no round left"| roundsExhausted
  deliveryReview -->|"no round left"| roundsExhausted
  baseline -->|"blocked"| escalate
  alternatives -->|"blocked"| escalate
  designSec -->|"blocked"| escalate
  codeSec -->|"blocked"| escalate
  acceptance -->|"blocked"| escalate
  components -.->|"confirm sent back with needs-info"| catalog
  components -->|"the catalog not confirmed,<br/>or a pack's rule asks"| awaitPerson["await-person"]
  implement -->|"requirement needs a decision:<br/>pause with actionable feedback"| awaitPerson
  awaitPerson -.->|"a decision"| components
  awaitPerson -.->|"baseline proposal approved"| readiness
  awaitPerson -.->|"alternatives proposal approved"| select
  awaitPerson -.->|"design proposal approved"| technical
  awaitPerson -.->|"code proposal approved"| validateDelivery
  awaitPerson -.->|"acceptance proposal approved, verified delivery"| marked
  awaitPerson -.->|"acceptance proposal approved, nothing to implement"| completeNode
  awaitPerson -.->|"revised requirements;<br/>confirm again before design"| confirmCatalog
  awaitPerson -.->|"rejected or expired"| escalate
```

Any step whose pack has a rule moves to `await-person` and back the same way. The picture draws one: `design.components` waiting until a person confirms the catalog.

A checkout the git server refuses, at the survey or at the catalog step, is recorded as the next readiness round's verdict, `NEEDS_CLARIFICATION`, naming the refusal. Neither step is recorded as succeeded, so the run waits for answers, and the refusal counts toward `max-clarification-rounds`. The catalog step does the same when the checkout's spec file no longer matches the one recorded. `rounds-exhausted` asks a person when the readiness pack has a `failed` rule; the shipped pack has none, so the run escalates. The design review's rounds are spent when the last one still asks for changes. The factory marks that review `final`, and the shipped design review pack's `output` rule asks a person about it before the route reads it: an approval lets the components and the task plan stand, and the technical design follows. Without such a rule, `rounds-exhausted` escalates the run with `design-review-rounds`. After `tests.setup`, an assured run takes the acceptance checkpoint and then `complete` when no checkout has a unit the factory tests, as on every run without a checkout. An unassured run completes there. The test review's rounds are spent the same way, but approval of its final round only permits the test round to stand. When there is a requirement to implement, the next branch is delivery. An assured run then takes acceptance. Only a completed verified delivery marks this run's requirements implemented, and only against the candidate that passed every delivery gate. Without such a rule, `rounds-exhausted` escalates the run with `review-rounds`. `complete` marks a verified delivery, adds the run to its memory contexts, and the run is recorded `completed` when the graph ends. [Judging readiness](asdlc-readiness.md), [Designing from a ready verdict](asdlc-design.md) and [Writing failing tests](asdlc-tests.md) are the lessons.

## Inside a step node

Every step node runs `RunPass.step`. Downstream work is subject to catalog confirmation, including a new confirmation after requirements change. Then [StepRunner](chapters/domain/agent/StepRunner.md) runs the attempts, and the outcome decides how the node ends. A request the step opens does not end the node: the step keeps the request's stop and returns, and the route takes the run to `await-person`, where it waits.

```mermaid
flowchart TD
  stepNode(["A step node: RunPass.step"]) --> isDesign{{"A step after the catalog, other than<br/>security.review: components, architecture.select,<br/>risks, task plan, traceability, the design<br/>review, technical, testing or delivery?"}}
  isDesign -->|no| runner
  isDesign -->|yes| unconfirmed{{"An ask the catalog step wrote<br/>that no person has confirmed?"}}
  unconfirmed -->|no| runner
  unconfirmed -->|yes| approved{"A person approved the confirm<br/>request, and no step ran since?"}
  approved -->|no| confirmGate["HumanGate.confirm opens a request, awaiting-approval,<br/>and the route goes to await-person.<br/>A pack with no confirm rule:<br/>escalated, unconfirmed-catalog"]
  approved -->|yes| serverConfirms{{"The spec server accepts each<br/>requirement by user and<br/>confirms every ask?"}}
  serverConfirms -->|"not yet"| confirmGate
  serverConfirms -->|yes| runner
  runner["StepRunner.run, with the pack's tries rules<br/>and a person's needs-info note"] --> attempts["Attempts, retried by kind"]
  attempts --> stepOutcome{"StepOutcome"}
  stepOutcome -->|Succeeded| returned["The node returns,<br/>and the route reads the board"]
  stepOutcome -->|Failed| failedReason{"The reason"}
  failedReason -->|"prompt-injection, harmful-request<br/>or screen-unavailable"| screenedStep["escalated with the reason"]
  failedReason -->|"any other"| failedRule{"The pack has<br/>a failed rule?"}
  failedRule -->|yes| askPerson["HumanGate.failed opens a request,<br/>awaiting-decision, and the route<br/>goes to await-person"]
  failedRule -->|no| failedRun["failed with the reason"]
  stepOutcome -->|Escalated| escalatedRule{"The pack has<br/>a failed rule?"}
  escalatedRule -->|yes| askPerson
  escalatedRule -->|no| escalatedRun["escalated: consecutive-failures"]
  stepOutcome -->|Terminated| terminatedRun["terminated with the reason"]
  stepOutcome -->|Paused| pausedRun["HumanGate.paused opens a request,<br/>awaiting-decision, and the route<br/>goes to await-person"]
```

The runner classifies each failure by its kind and decides:

- A failure of a run budget or deadline (`token-budget`, `cost-budget`, `step-deadline`, `run-deadline`, `step-limit`) is `Terminated`. Any other fatal failure is `Failed`, and a fatal failure is never retried.
- A pack's `tries` rule counts the failures of the kinds it names, and those failures are left out of the limits below. When its count is reached, the step is `Paused` for a person.
- `max-consecutive-failures` failures in a row, 3 by default, is `Escalated`, unless the last one is fatal.
- More failures of one kind than its retries is `Failed`: 2 transient retries, 2 conflict retries and 1 semantic retry by default.
- Otherwise the step tries again. A transient failure waits 1 second, doubling to at most 8. A conflict, where another writer moved the board, tries again at once. A semantic failure tries again with a note that says what was wrong. No attempt starts after the 5-minute `step-deadline`, counted from when the runner took the step.

### One attempt

The survey's attempt opens the checkouts, and calls its model only when no stored picture matches them:

```mermaid
flowchart TD
  surveyAttempt(["An architecture.survey attempt"]) --> opened{"The git server opens<br/>every checkout?"}
  opened -->|no| surveyRefused["The refusal is recorded<br/>as the next readiness round,<br/>NEEDS_CLARIFICATION.<br/>The survey is not recorded."]
  opened -->|yes| unchanged{{"A stored picture whose source<br/>fingerprint still matches?"}}
  unchanged -->|yes| reused["The stored picture"]
  unchanged -->|no| anyFiles{"A checkout to read?"}
  anyFiles -->|no| emptyPicture["An empty picture is recorded"]
  anyFiles -->|yes| surveyModel["The survey model writes<br/>the picture from an index"]
  reused --> narrativeScreen{"The screen passes<br/>the narrative?"}
  surveyModel --> narrativeScreen
  narrativeScreen -->|no| narrativeRefused["A fatal failure with<br/>the screen's reason"]
  narrativeScreen -->|yes| pictureRecorded["The picture is recorded"]
```

An attempt at readiness, the catalog or a design step goes through PackAgent, after a check of its own at the catalog step, the design review and the technical design:

```mermaid
flowchart TD
  attempt(["An attempt at any other step"]) --> whichStep{"Which step?"}
  whichStep -->|requirements.catalog| prepared{{"The checkouts are ready, and the<br/>spec file is the one recorded?"}}
  prepared -->|no| catalogRefused["The refusal is recorded as<br/>the next readiness round.<br/>The model is not called, and<br/>the catalog is not recorded."]
  prepared -->|"yes, and the request<br/>is recorded as an ask"| packAgent
  whichStep -->|architecture.design-review| wroteAny{{"This run wrote a requirement<br/>in a checkout?"}}
  wroteAny -->|no| designApproval["An approval is recorded<br/>without calling the model"]
  wroteAny -->|yes| designModel["PackAgent: the model reviews the design,<br/>and may load an area of the repository"]
  designModel --> designScreen{{"The screen passes<br/>the findings?"}}
  designScreen -->|no| designRefused["The review is taken back,<br/>and the run escalates"]
  designScreen -->|yes| designRecorded["The review is recorded, marked final<br/>when it still asks for changes<br/>on the last round"]
  whichStep -->|design.technical| application{{"The application can be read:<br/>the one the start named,<br/>one in a person's note,<br/>or the session folder?"}}
  application -->|"no, and the pack<br/>asks on failure"| technicalWaits["A fatal schema-invalid<br/>failure that names the<br/>problem, so a person is asked"]
  application -->|"no, and no failed rule"| noApplication["The model is told that<br/>no application was located"]
  application -->|yes| surveyScreen{{"The screen passes the<br/>application survey?"}}
  surveyScreen -->|no| technicalRefused["escalated with<br/>the screen's reason"]
  surveyScreen -->|yes| packAgent
  noApplication --> packAgent
  whichStep -->|"readiness and the<br/>other design steps"| packAgent
  packAgent["PackAgent: models, budgets, tools,<br/>the reply and its output guard"] --> writes{{"A catalog or technical reply:<br/>the spec server takes the writes,<br/>and validate_spec passes?"}}
  writes -->|no| specRefused["spec-refused,<br/>a semantic failure.<br/>The attempt's writes<br/>are taken back."]
  writes -->|"yes, or nothing to write"| success["The success is recorded.<br/>A catalog success records its asks,<br/>posts its criteria on the board and<br/>files the requirements for later runs.<br/>A technical success writes<br/>design/technical-design.md, ending<br/>with what the design review found."]
```

A testing step's attempt calls its model through PackAgent only when there is something to set up or to cover. The agent only reads; [TestingSteps](chapters/adapter/graph/TestingSteps.md) makes every write and every test run through the checkout's spec server:

```mermaid
flowchart TD
  testAttempt(["An attempt at a testing step"]) --> whichTest{"Which step?"}
  whichTest -->|tests.setup| inspect["Each checkout's spec server reads its facts<br/>with project_inspect. The screen reads them,<br/>and they are recorded and remembered."]
  inspect --> baseline["Each unit the factory tests runs its<br/>tests once, the baseline, and the<br/>screen reads every run"]
  baseline --> gaps{"A unit lacks a unit-test<br/>framework or Cucumber?"}
  gaps -->|no| noModel["The success is recorded<br/>without calling the model"]
  gaps -->|yes| setupModel["PackAgent: the model chooses<br/>a recipe for each gap"]
  setupModel --> apply["The spec server applies the recipes,<br/>inspects again and runs the tests"]
  apply --> setupChecks{{"No gap is left, the build compiles,<br/>and no test fails that passed before?"}}
  setupChecks -->|no| setupFailed["setup-incomplete or setup-broke-build,<br/>a semantic failure. The attempt's<br/>writes are taken back."]
  setupChecks -->|yes| setupRecorded["The facts and the runs are recorded"]
  whichTest -->|"tests.scenarios, tests.unit<br/>or architecture.review"| written{{"This run wrote a requirement in<br/>a checkout with a unit the factory tests?"}}
  written -->|no| noModel
  written -->|"yes, at tests.scenarios<br/>or tests.unit"| testModel["PackAgent: the model writes the scenarios,<br/>or the tests, stubs and methods"]
  testModel -->|tests.scenarios| features{{"The spec server writes the feature<br/>files, and validate_spec passes?"}}
  features -->|no| specRefused["spec-refused. The attempt's<br/>writes are taken back."]
  features -->|yes| draftRecorded["The draft is recorded"]
  testModel -->|tests.unit| stubs["The spec server writes the stubs,<br/>the methods on types that exist,<br/>then the tests"]
  stubs --> defined{{"A step definition matches<br/>every step of the scenarios?"}}
  defined -->|no| notRed["tests-not-red. The attempt's<br/>writes are taken back."]
  defined -->|yes| redRun["Each unit's tests run,<br/>and the screen reads the run"]
  redRun --> red{"RedCheck judges the run<br/>against the baseline"}
  red -->|RED| redRecorded["The success carries the run"]
  red -->|"UNVERIFIED: runner unavailable"| unverified["A person can review the tests,<br/>but delivery still needs recorded RED evidence"]
  red -->|NOT_RED| notRed
  written -->|"yes, at architecture.review"| outline["Each unit's spec server outlines the packages<br/>and types the tests touch with source_outline,<br/>and the screen reads the outline"]
  outline --> reviewModel["PackAgent: the model reviews the round,<br/>and may read the code with source_read"]
  reviewModel --> findingsScreen{{"The screen passes<br/>the findings?"}}
  findingsScreen -->|no| findingsRefused["The review is taken back,<br/>and the run escalates"]
  findingsScreen -->|yes| reviewRecorded["The review is recorded, marked final when it<br/>still asks for changes on the last round. One that<br/>approves after a send-back ends design/technical-design.md<br/>with what the earlier rounds of both reviews found."]
```

The facts, the runs and the outline come from the client's repository, so the screen reads them before any prompt does, as it reads the failure a retry is told about. The findings of both reviews quote that code and later prompts carry them, so the screen reads them too. A refusal fails the step with the screen's reason, and the pass escalates the run. [Writing failing tests](asdlc-tests.md) has the rules for RED and the commands a run may use.

The [delivery steps](asdlc-delivery.md) add a separate evidence chain. A model proposes production Java edits; checkout code enforces the affected source roots, journals the edits, and records the actual diff from RED. The build node does not use `PackAgent`: it invokes the fixed runner and binds fresh test and coverage outcomes to the candidate. An assured run then reviews the applied code at the code checkpoint. The independent decision judge reads that diff, the criteria and the tests. The final architecture review reads the same candidate against the approved design. An assured run then takes the acceptance checkpoint. A verified delivery then marks this run's requirements implemented when `complete` runs. A send-back discards superseded changes and evidence; a resumed pass cannot use an approval of an older candidate to complete.

[PackAgent](chapters/adapter/agent/PackAgent.md) checks each call, in this order:

1. [ModelFailover](chapters/adapter/agent/ModelFailover.md) orders the agent's models and skips one that is disabled, taken out of routing by the canary, missing, or over its token or cost budget.
2. [ContextPlanner](chapters/domain/agent/ContextPlanner.md) fails the call with `context-budget` when the prompt and the required memory do not fit the model's window: a fatal failure on the first model, a skip on a fallback.
3. [CallGuardAdvisor](chapters/adapter/agent/CallGuardAdvisor.md) refuses a call over the context, run token or cost budget, and after the call fails a truncated prompt (`context-truncated`) and a bad finish (`output-truncated`, `refused`, `unexpected-finish`, `tool-limit`).
4. Tools: [CountedToolCallback](chapters/adapter/agent/CountedToolCallback.md) answers a call past the pack's `tool-maximums` with `tool-max`, which the model reads as the tool's result. [ScreenedToolCallback](chapters/adapter/agent/ScreenedToolCallback.md) withholds a result the screen refuses. [CappedToolCallback](chapters/adapter/agent/CappedToolCallback.md) cuts a result to 1,000 tokens. [ToolContractAdvisor](chapters/adapter/agent/ToolContractAdvisor.md) fails an attempt that ran a tool fewer times than its `tool-minimums` (`tool-minimum`).
5. [ReplyParser](chapters/adapter/agent/ReplyParser.md) fails an empty reply (`empty-output`), one that does not fit the output's schema (`schema-invalid`) and one it cannot read (`unparseable`).
6. A failure a fallback can mend, such as a rate limit, a provider that is down, a timeout or a spent budget, tries the next model. When every model is skipped or fails, the step fails with `no-model-available`.
7. An attempt with an MCP call that did not carry this agent fails with `mcp-unverified`.
8. The agent's output guard checks the answer, as the table below says.
9. [BoardWriter](chapters/adapter/agent/BoardWriter.md) appends at the board head it read. When another writer moved it, the attempt fails with `board-moved`, a conflict.

### Each agent and its checks

| Step | Model role | Output guard | Asks a person | Tools |
| --- | --- | --- | --- | --- |
| `architecture.survey` | design | [ArchitectureBriefGuard](chapters/domain/readiness/ArchitectureBriefGuard.md): a narrative, which the screen then reads | never | none |
| `security.review` at `baseline` | review | Checkpoint report of the survey; a critical proposal becomes the first requirement | `security-proposal` when auto-approve is off | `board` |
| `readiness` | decision | [ReadinessGuard](chapters/domain/readiness/ReadinessGuard.md) corrects the verdict: `repository-required`, `repository-known`, `ready-without-citation`, `contradictory-criteria`, `design-deferred` | never | `repositories_for_client` |
| `requirements.catalog` | decision | [CatalogGuard](chapters/domain/readiness/CatalogGuard.md), then the spec server's `validate_spec` | `failed`, an overlap, `confirm` before design | the spec server's requirement reads |
| `design.components` | design | [DesignGuard](chapters/domain/design/DesignGuard.md): every component cites a requirement, and every criterion is cited | never | `board`, `architecture-area`, memory search, the spec server's requirement reads |
| `security.review` | review | Checkpoint report; a critical proposal becomes the first requirement | `security-proposal` when auto-approve is off | `board` |
| `architecture.select` | review | Chooses among the first draft's options | escalates with `selection-unconfirmed` when the selection requires confirmation and none approved | none |
| `design.risks` | design | [RiskGuard](chapters/domain/design/RiskGuard.md) | never | the spec server's requirement reads |
| `design.task-plan` | design | [TaskPlanGuard](chapters/domain/design/TaskPlanGuard.md), as `traceability` | never | the spec server's requirement reads |
| `traceability` | decision | [TraceabilityGuard](chapters/domain/design/TraceabilityGuard.md), as `traceability` | never | the spec server's requirement reads |
| `architecture.design-review` | review | [DesignReviewGuard](chapters/domain/design/DesignReviewGuard.md): each finding points at a component on the newest draft or a task on the newest plan, and cites a criterion the draft cites; then the screen reads the findings | `failed`, a final review that still asks for changes | `board`, `architecture-area`, the spec server's requirement, project and source reads |
| `design.technical` | design | [TechnicalDesignGuard](chapters/domain/design/TechnicalDesignGuard.md), then `validate_spec` | `failed`, an open technology choice | `board`, the spec server's requirement reads |
| `tests.setup` | decision | [TestSetupGuard](chapters/domain/testing/TestSetupGuard.md): only a recipe `project_inspect` offered the unit, and one for every unit with a gap; then no gap is left and the build still compiles | `failed` | `board`, the spec server's requirement and project reads |
| `tests.scenarios` | design | [ScenarioGuard](chapters/domain/testing/ScenarioGuard.md): a Given, a When and a Then in each scenario, and a scenario for every criterion of the requirements this run wrote; then `validate_spec` | never | `board`, the spec server's requirement and project reads |
| `tests.unit` | design | [RedTestsGuard](chapters/domain/testing/RedTestsGuard.md): a unit test tagged with each requirement, a stub only of a type that does not exist, and a method only on one that does; then [RedCheck](chapters/domain/testing/RedCheck.md) judges the run | `failed`, a run this host could not make | `board`, the spec server's requirement, project and source reads |
| `architecture.review` | review | [ArchitectureReviewGuard](chapters/domain/testing/ArchitectureReviewGuard.md): each finding points at a scenario, stub, method or test this run wrote, and a home is a production type the unit has; then the screen reads the findings | `failed`, a final review that still asks for changes | `board`, the spec server's requirement, project and source reads |
| `development.implement` | design | Production-only Java edits against the RED baseline, or an actionable blocker | Requirement blocker | Scoped source reads |
| `build.check` | None | Fixed Maven `verify` or Gradle `check`, client coverage gates, and fresh passing results for the tests that went RED | No approval in lieu of execution | The factory calls the fixed spec runner |
| `security.review` at `code` | review | Reads the applied change and the GREEN build | `security-proposal` when auto-approve is off | `board` |
| `development.validate` | decision | The independent judge cites the applied diff, acceptance criteria and tests | No approval in lieu of evidence | Read-only |
| `architecture.delivery-review` | review | Design fit and approval of the same candidate the build checked | No approval in lieu of final review | Read-only |
| `security.review` at `acceptance` | review | Last checkpoint before complete | `security-proposal` when auto-approve is off | `board` |

A guard failure is `schema-invalid` unless the table says `traceability`, and a `validate_spec` failure is `spec-refused`. A setup that leaves a gap open or breaks the build is `setup-incomplete` or `setup-broke-build`, and tests that are not RED are `tests-not-red`. ReadinessGuard does not fail an attempt: it rewrites the verdict, and each correction counts as a guardrail violation. [SpecMcpTools](chapters/adapter/agent/SpecMcpTools.md) decides the MCP tools: no agent is given `run_command` or a spec write, every call an agent makes to the server is `by: automatic`, the catalog and design agents get the requirement reads, the testing and delivery agents and their reviewers get only scoped reads, the git server's tools stay off every agent, and an unknown tool is given only when the pack lists it under `mcp-tools`.

## Where a person decides

[HumanGate](chapters/domain/run/HumanGate.md) asks a person when a rule in an agent's pack holds. The shipped rules include the implementation step's requirement blocker. Its request shows the feedback and offers needs-info or reject, not approval of the blocker.

```mermaid
flowchart TD
  subgraph shipped [Rules in the shipped packs]
    catalogFailed["requirements.catalog: failed"]
    catalogOverlap["requirements.catalog: output,<br/>the reply names an overlap"]
    catalogConfirm["requirements.catalog: confirm,<br/>before the first design step"]
    designReviewFailed["architecture.design-review: failed"]
    designReviewFinal["architecture.design-review: output, a final<br/>design review that still asks for changes"]
    technicalFailed["design.technical: failed"]
    technicalOpen["design.technical: output,<br/>a technology choice left open"]
    setupFailed["tests.setup: failed"]
    unitFailed["tests.unit: failed"]
    unitUnverified["tests.unit: output, a run<br/>this host could not make"]
    reviewFailed["architecture.review: failed"]
    reviewFinal["architecture.review: output, a final<br/>review that still asks for changes"]
    requirementBlocker["development.implement: a requirement blocker<br/>with actionable feedback"]
    securityProposal["security.review: a critical proposal<br/>when auto-approve is off"]
  end
  shipped --> sentBack{{"The step was sent back<br/>max-reruns times already?"}}
  sentBack -->|yes| rerunsExhausted["escalated: reruns-exhausted"]
  sentBack -->|no| request["HumanGate opens a request: the pack's page,<br/>its outcomes and form, and a link of<br/>its own for each inbox"]
  request --> waitingForPerson["The run waits inside await-person:<br/>awaiting-approval for a review rule,<br/>awaiting-decision for a failure rule.<br/>A pass with no decision waits there again."]
  waitingForPerson -->|"no decision by the expiry"| expiredRequest["The next pass resumes the wait,<br/>and the route escalates:<br/>decision-expired"]
  waitingForPerson --> decision{"The decision, read from the board<br/>by the next pass, which resumes<br/>the run inside await-person"}
  decision -->|approve| stands["The output stands. For confirm, the spec<br/>server is sent by: user and the ask is confirmed."]
  decision -->|proceed| rerun["The step runs again,<br/>with fresh failure counts"]
  decision -->|needs-info| rerunNote["The step runs again, with the<br/>person's note as its retry note"]
  decision -->|reject| rejectedRun["failed: rejected-by-person"]
```

A request stays open 72 hours by default (`expires`), and a person may send one step back twice (`max-reruns`). A `needs-info` on the confirm request sends the catalog step back, so it writes the requirements again. A run never asks when a budget, the run deadline, the kill switch or a screen refusal stops it. [Asking a person](asdlc-human-review.md) has the rules, the page and the inboxes, and [HumanRules](chapters/domain/agent/HumanRules.md) the defaults.

## The limits

Each limit is in [application.yml](../factory-app/src/main/resources/application.yml) under `factory.runs`, unless named otherwise. [RunLimits](chapters/domain/run/RunLimits.md) holds them.

- `max-steps`: `terminated` with `step-limit`. Review and delivery rounds count toward the run's step budget.
- `max-tokens`, 1,200,000 over every attempt: `terminated` with `token-budget`.
- `max-duration`, 30 minutes from the first start, less the time a person's request kept the run waiting: `terminated` with `run-deadline`.
- `max-clarification-rounds`, 3 readiness verdicts: `escalated` with `clarification-rounds`.
- `max-questions`, 5 questions in one round's notice.
- `max-design-review-rounds`, 2 design review rounds, so one send-back of the components or the task plan. The last round's review that still asks for changes goes to a person; without a rule to ask one, the run is `escalated` with `design-review-rounds`.
- `max-review-rounds` bounds test review and delivery send-backs. A person may let the last test round stand under the test review pack's rule; exhausted delivery rounds do not deliver.
- `step-deadline`, 5 minutes from when a step starts or resumes: `terminated` with `step-deadline`.
- `transient-retries` 2, `conflict-retries` 2, `semantic-retries` 1, and `max-consecutive-failures` 3.
- `lease`, 30 seconds: a pass renews its work's turn every third of it, and the turn of an instance that died frees itself when it runs out.
- A pack's `human` block: `expires` 72 hours and `max-reruns` 2.
- `spring.ai.tools.limits`: 5 calls of each tool and 20 in all in one model call, and a pack's `tool-minimums` and `tool-maximums`, which no shipped pack sets.
- `factory.context.tool-result-max-tokens`: 1,000 tokens of each tool result.
- `factory.governance.kill-switch`: no step starts while it is engaged.

## The improvement graph

The improvement pass reads the recording of a pass that has already stopped. [ImprovementWorker](chapters/adapter/improvement/ImprovementWorker.md) leases one recording at a time, and [GraphImprovementWorkflow](chapters/adapter/graph/GraphImprovementWorkflow.md) walks a straight graph that ends at the first decision.

```mermaid
flowchart TD
  recorded(["ImprovementRunObserver: the pass stopped,<br/>and its recording waits"]) --> lease["ImprovementWorker leases it for 5 minutes"]
  lease --> triage["improvement.triage"]
  triage --> kind{"The change kind"}
  kind -->|"none or instruction"| decided["Decided: the judgment is kept"]
  kind -->|"pack, code or configuration"| prior["The agent's 5 most recent judgments"]
  prior --> draft["improvement.draft"]
  draft --> review["improvement.review"]
  review --> acceptCheck{{"Review accepts, and the<br/>allowlist allows every edit?"}}
  acceptCheck -->|yes| decided
  acceptCheck -->|no| redraft["improvement.draft once more,<br/>with the findings"]
  redraft --> rereview["improvement.review"]
  rereview --> settle["settle: still rejected becomes an instruction"]
  settle --> decided
  decided --> publishable{{"Accepted, and a pack, code<br/>or configuration change?"}}
  publishable -->|yes| branch["A local improve/ branch, and a<br/>pull request when factory.improvement.git.enabled"]
  publishable -->|no| storedJudgment["The judgment and a preview<br/>of its diff are stored"]
```

Triage, draft and review are isolated subagents on the decision model. Their calls are not factory runs, so they are not recorded on the board and cannot start another pass. A node that fails decides the pass as an instruction. Publishing is off in the shipped settings and never merges. [Judging a stopped pass](asdlc-improvement.md) is the lesson.

## What the pictures leave out

- [FactoryGraph](chapters/adapter/graph/FactoryGraph.md) gives the start, step nodes, `rounds-exhausted` and both waits conditional edges to the route's destinations. The first edge calls `RunPass.reroute()`, which asks `HumanGate.hold` and reads `FactoryRoute.next` once, and the other edges test that route. The pictures draw only the moves the route can make, and each wait as one node. `complete` leads to the graph's end; `escalate` stops the pass.
- Retries happen inside a step node. The board records every attempt, and no edge leads from a node back to itself.
- The admin Workflow tab draws [WorkflowView](chapters/adapter/graph/WorkflowView.md)'s shape, including the test send-backs, implementation rework, the requirement pause, and the unavailable and exhausted delivery routes. It draws each wait as one node, with generic person-wait edges for pack rules. Each step holds its attempts, and review nodes show their recorded rounds and findings. An undecided person request marks `await-person` as the current node. Otherwise, the current node comes from `FactoryRoute.next`.

## Redrawing the picture

The picture at the top is drawn from `docs/site/assets/factory-graph.mmd`. Redraw it from the repository root when a class it names changes. `puppeteer.json` names the local Chrome, such as `{"executablePath": "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"}`.

```bash
npx -y -p @mermaid-js/mermaid-cli@12.2.0 mmdc -i docs/site/assets/factory-graph.mmd -o docs/site/assets/factory-graph.svg -b white -p puppeteer.json
```

Keep `htmlLabels: false` in its front matter. The labels are then SVG text, which every viewer draws, rather than HTML, which some viewers of an SVG file leave out.
