# The factory graph and its checks

This page draws the factory as the code runs it: every node of the run graph, every decision the route makes, every check on an agent's answer, and every place a person decides. The picture below is the whole run on one page. The sections after it take one part at a time, and each picture names the class that makes the decision. When a picture here and a chapter disagree, the chapter was generated from the source, and the source wins.

[![The factory graph: where a pass comes from, the checks around every node, the route, each step and its guard, where a person decides, and the improvement pass that judges a stopped run](site/assets/factory-graph.svg)](site/assets/factory-graph.svg ":ignore")

Select the picture to open it at full size. Read it from the top. A start or an answer waits for its work's turn, reaches [GraphRunDriver](chapters/adapter/graph/GraphRunDriver.md), the pass's hooks screen the text, and the walker moves through [FactoryGraph](chapters/adapter/graph/FactoryGraph.md) one node at a time. Before every node, the kill switch and the run's limits may stop it. After every node, [HumanGate](chapters/domain/run/HumanGate.md) and then [FactoryRoute](chapters/adapter/graph/FactoryRoute.md) read the board and name the next one, which is a person's wait while a request is open or a review is owed. A pass ends `completed`, `waiting`, `failed`, `escalated` or `terminated`. The improvement pass judges its recording afterwards, off the run.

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
  checkAll -->|yes| seen{"SeenDeliveries:<br/>taken before?"}
  seen -->|yes| duplicate["202, listed as a duplicate"]
  seen -->|no| queue[("The run intake queue, 202")]
  queue --> poller["IntakePoller takes each message"]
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
  accept --> turn["LeasedRunDriver waits for the work's turn: a lease<br/>on the work's pass-lease- board, renewed while<br/>the pass runs and given back when it stops"]
  turn --> driver(["GraphRunDriver.run: one pass"])
  subgraph again [A run driven again]
    hitlPage["The request page,<br/>HitlController"]
    adminAnswer["The admin work page,<br/>HumanRequestController"]
    screenOverride["POST /api/admin/screen-overrides"]
  end
  hitlPage --> desk{{"The answer fits the request's form,<br/>and HumanDesk records it: open,<br/>unexpired, the first for its key?"}}
  adminAnswer --> desk
  desk -->|no| deskRefused["Refused, and the run<br/>stays where it is"]
  desk -->|yes| turn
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
  surveyed -->|yes| anyVerdict{"A readiness verdict<br/>on the board?"}
  anyVerdict -->|no| roundOne["readiness, round 1"]
  anyVerdict -->|yes| newest{"The newest<br/>verdict's status"}
  newest -->|none| unknownVerdict["escalate: unknown-verdict"]
  newest -->|NEEDS_CLARIFICATION| rounds{{"The verdicts reach<br/>max-clarification-rounds?"}}
  rounds -->|yes| exhausted["rounds-exhausted:<br/>clarification-rounds"]
  rounds -->|no| answered{{"A prior-qa entry<br/>newer than the verdict?"}}
  answered -->|no| awaitAnswers["await-answers: awaiting-answers"]
  answered -->|yes| nextRound["readiness, the next round"]
  newest -->|READY| chain["The first of requirements.catalog,<br/>design.components, design.risks,<br/>design.task-plan, traceability and<br/>design.technical with no success"]
  chain -->|"all six have succeeded"| complete["complete"]
```

Readiness reads the survey's picture ahead of the requirements, and the client id and its repositories as a header. The catalog and design steps read the same picture and requirements, and the task plan, traceability and the technical design also read the newest component draft. A success a person sent back with `proceed` or `needs-info` does not count, so the route runs that step again.

Each wait is two nodes. The route names `await-answers` or `await-person`, and the walker enters `ask-answers` or `ask-person`, which keeps the wait's stop. `CheckpointFeature` saves its checkpoint, and the walker goes on over an edge with no condition into the wait itself, an `AgentNodes.interrupt` node that interrupts the run. A later pass that finds the reply on the board resumes the run inside the wait with `resumeResult`: the answer, the decision on the newest request, or its expiry, as a `HumanReply`. The wait returns it, and its edges read the route again from the board: an answer leads to the next readiness round, an approval on to the next step, a send-back to the same step again, and a rejection or an expiry to `escalate`. A pass that finds no reply resumes from the checkpoint and interrupts again inside the wait, without a second clarification round or request. Spring AI Agent tests the edges out of a resumed node again, so the preparing node's single edge is what brings every resume back into its wait.

These are the moves the route can make between nodes. A dotted move is a later pass, after an answer arrives.

```mermaid
flowchart TD
  startNode(["start"]) -->|"no requirements"| escalate["escalate"]
  startNode -->|"requirements posted"| survey["architecture.survey"]
  survey -->|"a checkout refused"| awaitAnswers["await-answers"]
  survey -->|"picture recorded"| readiness["readiness"]
  readiness -->|NEEDS_CLARIFICATION| awaitAnswers
  readiness -->|"rounds spent"| roundsExhausted["rounds-exhausted"]
  readiness -->|"no status"| escalate
  awaitAnswers -.->|"an answer, and the survey never succeeded"| survey
  awaitAnswers -.->|"an answer"| readiness
  readiness -->|READY| catalog["requirements.catalog"]
  catalog -->|"a checkout refused, or the spec file changed"| awaitAnswers
  catalog --> components["design.components"]
  components --> risks["design.risks"]
  risks --> taskPlan["design.task-plan"]
  taskPlan --> traceability["traceability"]
  traceability --> technical["design.technical"]
  technical --> completeNode(["complete"])
  components -.->|"confirm sent back with needs-info"| catalog
  components -->|"the catalog not confirmed,<br/>or a pack's rule asks"| awaitPerson["await-person"]
  awaitPerson -.->|"a decision"| components
  awaitPerson -.->|"rejected or expired"| escalate
```

Any step whose pack has a rule moves to `await-person` and back the same way. The picture draws one: `design.components` waiting until a person confirms the catalog.

A checkout the git server refuses, at the survey or at the catalog step, is recorded as the next readiness round's verdict, `NEEDS_CLARIFICATION`, naming the refusal. Neither step is recorded as succeeded, so the run waits for answers, and the refusal counts toward `max-clarification-rounds`. The catalog step does the same when the checkout's spec file no longer matches the one recorded. `rounds-exhausted` asks a person when the readiness pack has a `failed` rule; the shipped pack has none, so the run escalates. `complete` adds the run to its memory contexts, and the run is recorded `completed` when the graph ends. [Judging readiness](asdlc-readiness.md) and [Designing from a ready verdict](asdlc-design.md) are the lessons.

## Inside a step node

Every step node runs `RunPass.step`. A design step first checks that a person confirmed the catalog. Then [StepRunner](chapters/domain/agent/StepRunner.md) runs the attempts, and the outcome decides how the node ends. A request the step opens does not end the node: the step keeps the request's stop and returns, and the route takes the run to `await-person`, where it waits.

```mermaid
flowchart TD
  stepNode(["A step node: RunPass.step"]) --> isDesign{{"A design step: components, risks,<br/>task plan, traceability or technical?"}}
  isDesign -->|no| runner
  isDesign -->|yes| unconfirmed{{"An ask the catalog step wrote<br/>that no person has confirmed?"}}
  unconfirmed -->|no| runner
  unconfirmed -->|yes| approved{"A person approved<br/>the confirm request?"}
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

Every other step's attempt goes through PackAgent, after a check of its own at the catalog step and at the technical design:

```mermaid
flowchart TD
  attempt(["An attempt at any other step"]) --> whichStep{"Which step?"}
  whichStep -->|requirements.catalog| prepared{{"The checkouts are ready, and the<br/>spec file is the one recorded?"}}
  prepared -->|no| catalogRefused["The refusal is recorded as<br/>the next readiness round.<br/>The model is not called, and<br/>the catalog is not recorded."]
  prepared -->|"yes, and the request<br/>is recorded as an ask"| packAgent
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
  writes -->|"yes, or nothing to write"| success["The success is recorded.<br/>A catalog success records its asks,<br/>posts its criteria on the board and<br/>files the requirements for later runs.<br/>A technical success writes<br/>design/technical-design.md."]
```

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
| `architecture.survey` | design | [ArchitectureBriefGuard](chapters/domain/readiness/ArchitectureBriefGuard.md): a narrative, which the screen then reads | never | `run_command` |
| `readiness` | decision | [ReadinessGuard](chapters/domain/readiness/ReadinessGuard.md) corrects the verdict: `repository-required`, `repository-known`, `ready-without-citation`, `contradictory-criteria`, `design-deferred` | never | `run_command`, `repositories_for_client` |
| `requirements.catalog` | decision | [CatalogGuard](chapters/domain/readiness/CatalogGuard.md), then the spec server's `validate_spec` | `failed`, an overlap, `confirm` before design | the spec server's tools |
| `design.components` | design | [DesignGuard](chapters/domain/design/DesignGuard.md): every component cites a requirement, and every criterion is cited | never | `board`, `architecture-area`, memory search, the spec server's tools |
| `design.risks` | design | [RiskGuard](chapters/domain/design/RiskGuard.md) | never | the spec server's tools |
| `design.task-plan` | design | [TaskPlanGuard](chapters/domain/design/TaskPlanGuard.md), as `traceability` | never | the spec server's tools |
| `traceability` | decision | [TraceabilityGuard](chapters/domain/design/TraceabilityGuard.md), as `traceability` | never | the spec server's tools |
| `design.technical` | design | [TechnicalDesignGuard](chapters/domain/design/TechnicalDesignGuard.md), then `validate_spec` | `failed`, an open technology choice | `board`, the spec server's tools |

A guard failure is `schema-invalid` unless the table says `traceability`, and a `validate_spec` failure is `spec-refused`. ReadinessGuard does not fail an attempt: it rewrites the verdict, and each correction counts as a guardrail violation. [SpecMcpTools](chapters/adapter/agent/SpecMcpTools.md) decides the MCP tools: an agent given the spec server's tools is not given `run_command`, every call it makes to the server is `by: automatic`, and the git server's tools stay off every agent.

## Where a person decides

[HumanGate](chapters/domain/run/HumanGate.md) asks a person when a rule in an agent's pack holds. Two shipped packs have rules.

```mermaid
flowchart TD
  subgraph shipped [Rules in the shipped packs]
    catalogFailed["requirements.catalog: failed"]
    catalogOverlap["requirements.catalog: output,<br/>the reply names an overlap"]
    catalogConfirm["requirements.catalog: confirm,<br/>before the first design step"]
    technicalFailed["design.technical: failed"]
    technicalOpen["design.technical: output,<br/>a technology choice left open"]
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

- `max-steps`, 16 distinct steps: `terminated` with `step-limit`. The longest route is 10.
- `max-tokens`, 600,000 over every attempt: `terminated` with `token-budget`.
- `max-duration`, 30 minutes from the first start, less the time a person's request kept the run waiting: `terminated` with `run-deadline`.
- `max-clarification-rounds`, 3 readiness verdicts: `escalated` with `clarification-rounds`.
- `max-questions`, 5 questions in one round's notice.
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

- [FactoryGraph](chapters/adapter/graph/FactoryGraph.md) gives the start, every step node, `rounds-exhausted` and both waits a conditional edge to each of thirteen nodes: the eight steps, `ask-answers` and `ask-person`, which the route names `await-answers` and `await-person`, `rounds-exhausted`, `escalate` and `complete`. The first edge calls `RunPass.reroute()`, which asks `HumanGate.hold` and reads `FactoryRoute.next` once, and the other edges test that route. The edges out of a wait map the person's reply back to the work's id. The pictures draw only the moves the route can make, and each wait as one node. `complete` has one edge, to the graph's end, and `escalate` stops the pass.
- Retries happen inside a step node. The board records every attempt, and no edge leads from a node back to itself.
- The admin Workflow tab draws [WorkflowView](chapters/adapter/graph/WorkflowView.md)'s shape. It draws each wait as one node, and gives every step a move to `await-person` and back, labelled only at the catalog. It has no move from the survey or the catalog to `await-answers`, and none from `await-answers` back to the survey. The node it marks as current is `await-person` while the newest request is undecided. Otherwise it comes from `FactoryRoute.next`, so it names the node the engine runs next.

## Redrawing the picture

The picture at the top is drawn from `docs/site/assets/factory-graph.mmd`. Redraw it from the repository root when a class it names changes. `puppeteer.json` names the local Chrome, such as `{"executablePath": "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"}`.

```bash
npx -y -p @mermaid-js/mermaid-cli@12.2.0 mmdc -i docs/site/assets/factory-graph.mmd -o docs/site/assets/factory-graph.svg -b white -p puppeteer.json
```

Keep `htmlLabels: false` in its front matter. The labels are then SVG text, which every viewer draws, rather than HTML, which some viewers of an SVG file leave out.
