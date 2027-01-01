# Spring AI graph plan for factory-springai

Instructions for factory-springai 0.1.4. The Desktop memos `Spring_AI_Graph_Agent_Review_Plan.md` and `Agent_Review_Driver.md` assumed no repository and describe a greenfield adoption. This document replaces them. The graphs, gates, and model profiles already running stay. A later change starts from the deltas below.

The gap list is [factory-gaps.md](factory-gaps.md). That note already records the move onto Spring AI Agent 0.8.0. This page is the instruction for anyone reviewing or extending the graphs.

## Runtime

The build is Spring Boot 4.2.0, Spring AI 2.1.0, and `org.springframework.experimental.ai:spring-ai-agent:0.8.0`. The checkpoint module and `spring-ai-agent-a2a-server` move with that agent version. JDK is 25. The agent line is incubating. Spring's stated plan to fold it into Spring AI 3.0 in May 2027 is not this build.

`spring-ai-agent-a2a-server` 0.8.0 declares the A2A SDK at 1.4.0.Final. The reactor pins the SDK at 1.5.1.Final. Move the two pins together, after checking that every SDK member the adapter calls still has the signature it was compiled against.

Imports of `org.springframework.ai.agent` and `org.springframework.ai.graph` stay inside the packages the architecture tests already allow. In `factory-core` that is `adapter.graph` and `config` (`ArchitectureTest`). In `factory-app` that is `a2a` and `config` (`AppArchitectureTest`). Backends stay off the agent API (`ModuleArchitecture`).

`GraphAgent.builder(...).enable(...)` is how a run feature attaches. `GraphRunDriver` installs `CheckpointFeature` that way. A future capture feature would use the same hook. It is application code, not a Spring starter.

Jackson 3 is the JSON stack. The improvement workflow already imports `tools.jackson`. A new export uses that mapper.

Mandatory authorization and business rules stay in Java. A model classification is an input to a gate. It is not the release decision.

## Agents and graphs

`ModelGraphAgent` and `ToolCallLoop` are in the 0.8.0 jar and unused. Leave them unused. A specialist moves onto `ModelGraphAgent` only when it needs an internal graph that `PackAgent`'s ChatClient tool loop does not already provide. No specialist has that need.

The running split is:

- Orchestration is `GraphAgent`, in `GraphRunDriver`, `GraphImprovementWorkflow`, and `WorkAgent`.
- The run's specialists are `PackAgent` and `PackAgentFactory`. Those names are the factory's agents. Spring's `ChatClientAgent` is a different type, and the factory renamed its own agent so the two do not share a simple name.
- Improvement triage, draft, and review are `ChatClientAgent` subagents. They run isolated, read structured output, and use the decision model, or `factory.models.agents.improvement.*` when that override is set. Their calls do not go through the factory run, so they are not recorded on the board and cannot enqueue another pass.
- Deterministic steps stay Java nodes and hooks: `FactoryRoute`, `ReadinessGuard`, `PromptScreen`, `MemoryAdmissionService`, `CostGuard`, `HumanGate`, `KillSwitch`, and the improvement allowlist.

`GraphImprovementWorkflow` ends at the first decision. A draft that review or the allowlist rejects is drafted and reviewed once more, by a second pair of nodes. The allowlist is the publisher's constraint. Review cannot widen it.

## The run graph

The run is one board-routed sequence, defined by [FactoryRoute](chapters/adapter/graph/FactoryRoute.md). A caller posts the requirements. The screen reads them. After the survey, an assured run reviews the baseline, then readiness. The catalog waits for a person's confirmation before design. An assured first component draft is reviewed as alternatives and selected. The design review can return to components or the task plan. An approved design is reviewed at the design checkpoint before the technical design. A testable unit then goes through setup, scenarios, unit tests and `architecture.review`, the RED review. A run with no unit to test still takes acceptance on an assured run; a reviewed round with no requirement to implement has no delivery work. Otherwise the route continues through `development.implement`, `build.check`, the code checkpoint, `development.validate`, `architecture.delivery-review` and acceptance. A verified delivery then marks this run's requirements implemented when `complete` runs. Test defects return to scenarios or unit tests for fresh RED evidence and review. A requirement blocker pauses with actionable feedback; a revision must pass catalog confirmation again before dependent steps rerun. Code and architecture defects return to implementation. The run limits bound send-backs, and unavailable verification is a non-completing outcome.

The survey reads the repository and records a hashed picture before readiness. Clarification waits for a `prior-qa` entry newer than the verdict (`await-answers`), including when a checkout refusal becomes the next readiness verdict. A person's request waits at `await-person`. `escalate` is a terminal side node, and `rounds-exhausted` handles a spent review or clarification loop. The `clarification` agent id is reserved and unused. [The factory graph and its checks](factory-graph.md) draws the route and its gates.

`FactoryGraph` gives the start, every step, `rounds-exhausted` and each wait a conditional edge to every node, so a pass resumed after any node goes where the board says. Each wait, `await-answers` and `await-person`, is an `AgentNodes.interrupt` node entered from the node that prepares it over an edge with no condition, so a run resumed at the preparing node's checkpoint goes into the wait, where `resumeResult` hands it the reply the board holds. The walker tries a node's edges in order and re-runs predicates. The first predicate calls `RunPass.reroute()`, which caches the route from the board: the stop `HumanGate.hold` finds, or else `FactoryRoute.next`. Later predicates test that cache. That cache write is the one effect an edge predicate is allowed to have. Further predicates stay free of writes, tool calls, and authorization changes. Leave the single board read on the first edge: reading the board again on every predicate, or moving the read into a write somewhere else, changes the resume behavior the walker depends on.

The improvement graph is the same kind of sequence: triage, prior judgments, draft, review, accept, one redraft, one rereview, settle. It has no parallel nodes.

```mermaid
flowchart TD
    startNode[start] --> survey[architecture.survey]
    startNode -->|no requirements| escalate
    survey --> baseline[security.review baseline]
    survey -->|checkout refused| awaitAnswers[await-answers]
    baseline --> readiness
    readiness -->|needs clarification| awaitAnswers
    awaitAnswers -->|newer answer| readiness
    awaitAnswers -->|"newer answer, survey never succeeded"| survey
    readiness -->|rounds spent| roundsExhausted[rounds-exhausted]
    readiness -->|verdict without a status| escalate
    readiness -->|ready| catalog[requirements.catalog]
    catalog -->|"checkout refused, or spec file changed"| awaitAnswers
    catalog --> confirmCatalog[Catalog confirmation] --> components[design.components]
    components --> alternatives[security.review alternatives]
    alternatives --> select[architecture.select]
    select --> risks[design.risks]
    risks --> taskPlan[design.task-plan]
    taskPlan --> traceability
    traceability --> designReview[architecture.design-review]
    designReview -->|approved| designSec[security.review design]
    designSec --> technical[design.technical]
    designReview -->|a component finding| components
    designReview -->|task findings only| taskPlan
    designReview -->|rounds spent| roundsExhausted
    components -->|later rounds| taskPlan
    technical --> testsSetup[tests.setup]
    testsSetup -->|no unit to test| acceptance[security.review acceptance]
    acceptance -->|"no unit to test, or nothing to implement"| completeNode[complete]
    testsSetup -->|a unit to test| testsScenarios[tests.scenarios]
    testsScenarios --> testsUnit[tests.unit]
    testsUnit --> review[architecture.review]
    review -->|"no requirement to implement"| acceptance
    review -->|a scenario finding| testsScenarios
    review -->|code findings| testsUnit
    review -->|rounds spent| roundsExhausted
    review -->|"tests approved"| implement[development.implement]
    review -->|"RED evidence unavailable"| escalate
    implement --> buildCheck[build.check]
    buildCheck -->|"fresh GREEN"| codeSec[security.review code]
    codeSec --> validateDelivery[development.validate]
    validateDelivery -->|accepted| deliveryReview[architecture.delivery-review]
    deliveryReview -->|"same candidate approved"| acceptance
    acceptance -->|"verified delivery completed"| marked[Mark verified requirements implemented]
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
    components -->|"a person's request"| awaitPerson[await-person]
    implement -->|"requirement needs a decision:<br/>pause with actionable feedback"| awaitPerson
    awaitPerson -->|decided| components
    awaitPerson -->|"revised requirements;<br/>confirm again before design"| confirmCatalog
    awaitPerson -->|"rejected or expired"| escalate
```

Delivery authority stays on this path. `PromptScreen` runs before any agent reads the text. `ReadinessGuard` runs after the model. `HumanGate` holds the run on the board. The checkout layer controls production writes and records the applied candidate; the model cannot stand in for the deterministic build or the final review. A person confirming revised requirements cannot waive those gates. Improvement review cannot suppress a required check or the allowlist.

`FactoryRoute` stays the route. Replacing it with a planner would make a fixed sequence less deterministic. Embabel, LangChain4j, and AgentScope Java stay out. The board is the resume record between steps. Temporal's Spring AI module stays out until a run must survive a process crash in the middle of a model call. Between steps, a shared board backend already continues a `WAITING` or `RUNNING` run with the same attempt counts.

Upstream design notes about replaying a whole parallel node, and about ambiguous checkpoint paths for a repeated agent-as-tool, apply when a graph starts using `parallel` or agents-as-tools. Neither composition is in these graphs. Treat an upstream sentence as a review target for a future graph, not as a defect in this one.

## Checkpoints, identity, and evidence

`CheckpointFeature` saves a checkpoint after each completed node through `BoardCheckpointStore`, on the board's `checkpoints` slice. A pass resumes after the last node that completed, or routes from the start when the board has no checkpoint. A run waiting for answers or for a person resumes inside its wait, with the reply the board holds. `GraphRunDriver` deletes the checkpoint when the run reaches a final status. A final screen escalation (`prompt-injection`, `harmful-request`, `out-of-scope`, `screen-unavailable`) can be driven again. Every other final status is returned as stored.

Audit evidence is `RunArchive` and the board, including the journaled delivery candidate's diff, cited judgments, fresh build results and final approval. Superseded evidence does not authorize completion. The checkpoint is the resume cursor. A checkpoint and a git push or an HTTP call are not one transaction. The improvement publisher is a separate path, off the run: `factory.improvement.git.enabled` is false in the shipped settings, the path is allowlisted, and publishing never merges.

`RunIdentification` uses the work id for both the session id and the run id. Meters are the `app.ai.*` series in `AppMeters`: run status, step attempts, model route, tokens, cost, guardrail violations, readiness verdicts, clarification rounds, works waiting for answers, and memory writes. Prompt text stays out of logs. Leave Spring AI's prompt and completion export disabled.

A2A, when `factory.a2a.enabled` is on, wraps a `GraphAgent` in `ConvertingAgent` and serves it through the A2A SDK behind `factory.runs.token`. The task's `contextId` is the work. Task state and that task's checkpoint live in the instance that served them. A restart forgets them. The run remains on its board, and a new task for the same work continues it.

## Contracts and review questions

Map a new field onto a type the factory already has before adding a type:

- Request and scope: `RunRequest`, the work id, the client id, and the requirements on the board.
- Product: the board slices (`requirements`, `prior-qa`, catalog, design drafts, traceability) and `RunArchive`.
- Rule outcome: `ReadinessVerdict`, `ReasonCode`, `RunState`, the screen reason, and an improvement `Judgment`.
- Human decision: `HumanGate` and `HumanDecision`. A decision records what was decided, when, and who it came through: `inbox:<name>` for a link, `person:<name>` for an admin token. A link names its inbox, not the person who opened it, which is a gap in [factory-gaps.md](factory-gaps.md). It is not a reason to add a second approval service.
- Run identity: the work id, as `RunIdentification` already sets it, plus the `app.ai.*` meters.

Answer each review question from this tree. Mark a row Not verified when the evidence is an upstream document or an unrun scenario. `SpringAiAgentBehaviourTest`, `GraphRunDriverTest`, `GoldenSetTest`, `DesignGoldenTest`, and the screen suites are the execution evidence. An upstream DESIGN.md sentence is not an application defect until a test or a trace shows it on this factory.

| ID | Question | Where to look first |
| --- | --- | --- |
| A1 | Does every agent have one responsibility and an observable success condition? | `AgentId`, the packs under `factory-core/src/main/resources/agents/`, and one accepted and rejected case per pack. |
| A2 | Can any route skip a mandatory check? | `FactoryRoute` and a trace of a run that is missing requirements, a verdict, or a catalog. |
| A3 | Are tool permissions enforced in application code, on the server? | `SpecMcpTools` and each pack's `tools` and `mcp-tools`. No agent has `run_command`, and only readiness has `repositories_for_client`. The catalog and design agents have the spec server's requirement reads, and `AutomaticToolCallback` makes every call `by: automatic`, so no agent can mark a requirement accepted by a person. An unknown MCP tool is given only when the pack lists it. The improvement allowlist bounds what improvement may change. |
| A4 | Are conversation, private context, and persisted state chosen on purpose? | Improvement subagents run isolated. History for a run is the board. Chat memory stays excluded. |
| A5 | Can a restart duplicate an external action? | Board resume is between nodes. The improvement publisher and A2A task memory are the side-effect cases. |
| A6 | Are model calls, time, repair, and spend bounded for the whole run? | `RunLimits`, `CostGuard`, `spring.ai.tools.limits`, pack tool minimums and maximums, `GraphWalker.MAX_ITERATIONS` at 10,000. |
| A7 | Are uncertainty, refusal, malformed output, and a down dependency explicit outcomes? | `ReasonCode`, `FinishReasons`, screen escalation, and a verdict with no status. |
| A8 | Does review check the requirement and the resulting behavior? | `ReadinessGuard`, `GoldenSetTest`, `DesignGoldenTest`, and improvement review, which cannot override the allowlist. `DesignGuard` checks that the component draft cites every acceptance criterion. No guard checks that the requirements cover the request, which only the person who confirms the catalog sees: [Who checks the factory's assumptions](asdlc-verification.md). |
| A9 | Can an operator reconstruct the run without the model's narrative? | The board, `RunArchive`, and `app.ai.*`. Prompt text is omitted on purpose. |
| A10 | Can the workflow be stopped, reverted, or handed back to a person? | `KillSwitch`, `HumanGate`, and a final status that a later pass returns as stored. |

Scenarios that match gaps already recorded, and that a change in this area has to keep visible:

- A2A tasks and their checkpoints live in the serving instance. Another instance does not see them. The board run continues under a new task.
- The default spend ledger and the default memory are in-process. Shared resume and shared budgets require the configured backend.
- Intake is at-most-once. A crash between commit and handoff loses the delivery. A 202 means queued.
- Improvement git publishing is off by default, allowlisted, and never merges. There is no sandbox and no per-agent credential.
- An answer through a link is bound to the inbox it was sent to, not to a person. Anyone holding the link can answer it once.
- A checkpoint does not make a git or HTTP side effect atomic with the node that issued it.

Leave these scenarios out until the composition exists: replay of a parallel branch, resume of a repeated agent-as-tool, and a timeout of a separately operated evaluator service. The factory has none of those.

## Trajectory export and the admin UI

The tree does not export ATIF. `AtifTrajectoryFeature`, `TrajectoryJournal`, `AtifProjector`, `TrajectoryStore`, and `GraphDescriptorProvider` are names from the Desktop memo. They are not Spring types and they are not types in this repository. The Harbor validator command in that memo was not run here.

The admin UI is React 19, Vite, and React Router (`factory-admin-ui/package.json`). It has no Tailwind. The Workflow tab already draws the pipeline and the node the run is on from `WorkflowView`, as inline SVG, from `GET /api/admin/workflows`. `WorkflowView` calls `FactoryRoute.next`, so the page and the engine name the same node. A second topology library would draw the same graph again.

A later plan that authorizes trajectory export attaches capture beside `CheckpointFeature`, writes the durable journal before any asynchronous listener, and keeps `WorkflowView` as the topology. The export is a representation of a run. It is not a second executable graph. A file that validates says the representation passed its checks. It does not say the run succeeded.

## Models

Per-agent profiles already exist. `ModelRoleCatalog.settingsFor` merges three layers, lowest first: `factory.models.<role>`, the pack's `llm` block, then `factory.models.agents.[id]`. A higher layer wins key by key. Switching provider or model drops the model keys from the layers below it, so one model's `effort` or `num-ctx` cannot land on another model.

`ModelRole.DECISION` resolves temperature to 0, and `ModelSettings` refuses `temperature`, `top-p`, and `top-k` on every decision layer at startup. `ModelRole.DESIGN` defaults to 0.2 when the layer sets no temperature. The decision role covers readiness, the catalog, traceability, `tests.setup`, `tests.red-review`, `development.validate`, `memory-selector`, and the improvement agents. The independent implementation judge uses the in-JVM ModelJars decision model in the default configuration; `build.check` has no model. The design role covers the survey, the component draft, risks, the task plan, the technical design, the scenarios, the unit tests, and `development.implement`. The review role covers `security.review`, `architecture.select`, `quality.judge`, and the architecture reviews. The shipped OpenAI client is the Responses API.

The pinned baseline in `factory-core/src/main/resources/models/profiles.yml` is Qwen 3.6 35B-A3B for design and the live judge, and Qwen3 8B for the decision and screen path. An Ollama model is named by the most specific tag the registry publishes and by its `digest`. Startup fails an Ollama model with no digest, no tag, or the tag `latest`. `native-structured-output` stays off until a live suite has passed with it on for that model.

Qwen settings go through `ModelSettings` and the provider's key set. For Ollama, `OllamaSupport.keys()` is `top-k`, `seed`, `think`, and `num-ctx`. `min_p`, `repetition_penalty`, `presence_penalty`, and an Ollama `reasoning_effort` have no field. Adding a field is a change to `ModelSettings` and the provider support, with its own tests. `OpenAiChatOptions.extraBody` bypasses that chain.

`Qwen4_Model_Research_and_Upgrade.md` is not in this repository. A registry check made while correcting that memo found Ollama tags only at 35B-A3B size, so the decision role, which is Qwen3 8B, had no Qwen4 counterpart on this stack. Probe the registry again and pin the new digest before any profile edit. Assign Qwen4 to a role only when a tag of the right size exists and the existing harness has passed on it.

`DecisionModel`, `OllamaDecisionModel`, and the SystemOne starter are on Spring AI 2.1. [factory-gaps.md](factory-gaps.md) allows them as a replacement for the screen or for `GoldenSetTest`, and only after the candidate lets every text in `ScreenSet` through. The golden gate already runs. Jev, OpenJev, OneJev, and Kev stay out until an artifact, a license, and that gate exist. A typed decision is an observation on the decision role. It does not replace `ReadinessGuard` or the allowlist.

Compare a model change on the harnesses that already exist: `GoldenSetTest`, `DesignGoldenTest`, `ReviewOllamaIT`, `ReviewModelJarsIT`, `ScreenModelJarsIT`, and `AgentBenchSuite`. Keep held-out cases out of the set used to choose a profile. Keep a mandatory gate failure out of an average score.

## Standing limits

Leave Java, YAML, the POMs, and the admin UI alone when the task is to follow this page. A change that does edit them is a separate task, with the suites that cover the files it touches. A failing test or a coverage miss fails that build.

This page lives under `docs/` so `Chapters.scanned` does not treat it as an unclaimed root file. A markdown file at the repository root, other than `README.md`, fails `java factory-app/src/docs/Chapters.java check .`.
