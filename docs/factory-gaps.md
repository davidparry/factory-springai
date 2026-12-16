# Factory gaps and library replacements

Advisory note for `factory-springai` 0.0.28. It names what a 2026 autonomous deployment still lacks, which hand-built pieces a Spring Boot library can take over, and which pieces should stay in this codebase. It does not migrate the project.

Checked against the tree on 24 Nov 2026, again on 29 Nov for 0.0.12, on 4 Dec for 0.0.13, after runs moved onto Spring AI Agent 0.8.0 and the A2A server was added, and on 5 Dec, after the readiness guard's contradiction rule, the per-tool cap, the verdict and clarification meters, a waiting run's questions and the event intake, and on 14 Dec, after the catalog and design steps were given the spec tool's MCP server, with a review of which checks are independent of what they check, and again that day, after factory-spec-mcp, built in this repository, replaced the Rust spec tool as that server. The factory is Spring Boot 4.2.0 and Spring AI 2.1.0 (`pom.xml`), the current GA releases. A 2.1 type named in the gap table below is on this build and is not adopted yet.

Sources for the outside comparison:

- [Spring AI Agent announcement](https://spring.io/blog/2026/12/03/spring-ai-agent-announcement), 3 Dec 2026
- [Spring AI 2.1.0 GA](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/), Christian Tzolov, 20 Nov 2026
- [Spring AI guardrails](https://docs.spring.io/spring-ai/reference/2.1-SNAPSHOT/resilience/guardrails.html) and [session memory](https://docs.spring.io/spring-ai/reference/api/session.html)
- [Spring AI vs LangChain4j vs Embabel vs AgentScope Java](https://howtodoinjava.com/ai/java-ai-frameworks-compared/), versions checked 25 Oct 2026
- [Embabel agent guide](https://docs.embabel.com/embabel-agent/guide/1.5.3/)
- [Temporal Spring AI integration](https://docs.temporal.io/develop/java/integrations/spring-ai) (public preview)
- [Agent factory guardrails checklist](https://platformprotagonist.com/templates/agent-factory-guardrails-checklist/)
- [Responsible AI for agentic AI](https://aws.amazon.com/blogs/machine-learning/responsible-ai-for-agentic-ai-a-phased-roadmap-for-platform-and-application-teams/), AWS
- [Beyond task success](https://arxiv.org/abs/2604.19818) (evaluation, governance, orchestration, assurance)
- [Enterprise AI factory](https://adamwong.dev/research/enterprise-ai-factory)

## Already Spring AI

These behaviors already come from Spring AI. Rebuild none of them.

- The tool loop is `ToolCallingAdvisor`. Per-turn caps are `spring.ai.tools.limits` in `factory-app/src/main/resources/application.yml` (5 calls per tool, 20 total, return an error to the model). A pack may also set `tool-minimums` and `tool-maximums`. `ToolContractAdvisor` fails the attempt when a listed tool ran fewer times than its minimum. `CountedToolCallback` answers a call past a tool's maximum in one model call with a `tool-max` error the model reads, as the native caps do, and counts it as a guardrail violation with the tool's name. Spring AI still has no per-step minimum of its own.
- JSON schema repair is `validateSchema()` in `AgentRequests`. `StructuredOutputValidationAdvisor` retries a reply that does not match the schema and accumulates token usage across those retries.
- Chat, advisor, and tool calls are already observed. The factory adds its own `app.ai.*` meters in `AppMeters` for run status, step attempts, model route, tokens, cost, guardrail violations, readiness verdicts, clarification rounds, works waiting for answers, and memory writes. Prompt text is not logged.
- Provider retries sit under the step retry policy: OpenAI and Anthropic `max-retries: 1`, Ollama Spring retry `max-attempts: 1`. One extra provider call, then `ModelRouter`, then `StepRunner`.
- A run's pass is a Spring AI Agent 0.8.0 graph. `GraphRunDriver` walks it, `CheckpointFeature` saves a checkpoint after each node through `BoardCheckpointStore` to the board's `checkpoints` slice, and a pass after a restart resumes after the last node that completed. A run that waits for answers or for a person is interrupted inside an `AgentNodes.interrupt` node, and `resumeResult` resumes it there with the reply the board holds. The improvement worker's triage, draft and review are `ChatClientAgent` subagents on a graph of their own, `GraphImprovementWorkflow`.
- Another agent can reach the factory over A2A when `factory.a2a.enabled` is on. Spring AI Agent's A2A server turns a run into a task: `ConvertingAgent` reads a message's parts as a start or an answer, a wait as `input-required`, and the design as the task's artifacts, and `AgentExecutorAdapter` runs a pass for each message. The A2A Java SDK serves it over JSON-RPC, wired by hand rather than as CDI beans, behind `factory.runs.token`. The adapter's 0.8.0 release declares the SDK at 1.4.0.Final. The build holds the SDK at 1.5.1.Final, where every SDK member the adapter calls has the signature it was compiled against.
- Finish reasons are Spring AI 2.1's `FinishReasonCategory`. `FinishReasons` fails a reply by the category every provider's reasons are filed under, so no provider keeps a table of its own. It reads one raw reason itself: Spring AI files a request that overflowed the context window under `TRUNCATED`, the same as a reply cut at the output limit, and only the cut reply is worth another try.

## Keep hand-built

No current Spring Boot library replaces these. Spring AI Agent walks the run's graph, and these are what the graph's nodes and route are made of.

- `FactoryRoute` (`factory-core/src/main/java/com/davidparry/factory/adapter/graph/`), which the graph routes by. Embabel 1.5.3 runs on Spring AI and Spring Boot 4.1 and can plan actions with goal-oriented action planning. Published comparisons of Spring AI, LangChain4j, Embabel, and AgentScope say a fixed, auditable sequence is clearer as ordinary Java. The route is that sequence, read from the board after every node: survey the repository, judge requirements, wait for answers, write the catalog, then design. Replacing it with a planner would make the path less deterministic. LangChain4j and AgentScope Java are a second model stack, not a fill for a hole next to Spring AI.
- `MemoryStore`, the typed slices (`requirements`, `prior-qa`, `decisions`, `attempts`, `run-status`), and the optimistic head check. Spring AI 2.1 sessions are an append-only chat log with turn-boundary compaction. They are not a requirements and decisions board. A stale write is `MemoryConflictException` because the model must not land an answer on a board it never saw.
- `AdmissionGates`, `AnswerProposer`, `DecisionProposer`, confidence decay, pinning, and `ConsolidationPass`. A completed run proposes what it learned. Gates reject, reinforce, supersede, or contradict. Three level-0 statements of one type become one level-1 summary without a model call. Nothing is deleted. Session compaction does not implement that.
- `ModelRouter`, `CostGuard`, and `InMemoryTokenLedger`. Spring AI records tokens. It does not price a call from `models/profiles.yml`, enforce dollar windows, cool a provider, or order models as configured, cheapest, or smallest window that fits. Published LLM-gateway write-ups describe this shape as application code, not as a library.
- `CallGuardAdvisor` and `OllamaNoTruncation`. The advisor runs inside the tool loop and schema repairs. It refuses a prompt over the agent's ceiling or the run's remaining tokens, and it fails an Ollama reply whose reported prompt is far smaller than the estimate, because Ollama drops the start of an overflowing prompt without an error. Spring AI's Ollama request type has no field for that check.
- `ReadinessGuard`. Schema validation checks JSON shape. This guard asks for a public https repository URL before anything else when the requirements and the answers name none, and it downgrades `READY` when no acceptance criterion is cited, or when `CriteriaConflicts` finds two criteria of the newest requirements that contradict each other, and names which of the two holds as missing.
- `ContextPlanner`'s required-memory rule. Required slices go in first. If they do not fit, the step fails. Preferred and optional memory may be cut, and `memory-selector` may choose among them. Session compaction summarizes a transcript. It does not fail a step when required memory does not fit.
- The `ChatMemoryAutoConfiguration` exclusion in `FactoryApplication`. History lives on the board. Chat memory is deprecated in 2.1, for removal in 3.0, in favor of the Session API. Turning chat memory back on would duplicate the board.

Temporal's `io.temporal:spring-ai` module (public preview) records each model call as an activity so a workflow can replay it. With a shared board backend, such as the `jdbc` profile, this factory already resumes between steps from the board: a final status is returned as stored, and `WAITING` or `RUNNING` continues with the same attempt counts. Add Temporal only when a run must survive a process crash in the middle of a model call. Between steps, the board is already the resume record.

## Closed

These were gaps on 23 Nov 2026. The tree now does them. They are not missing.

- The readiness golden cases live under `factory-core/src/main/resources/golden/readiness/`, and the broken and design cases under `factory-core/src/test/resources/golden/`. `GoldenSetTest` runs each readiness case through the real readiness agent on a scripted model. A satisfying reply passes. A `READY` reply that drops a required citation fails. A case that names an unknown status fails at load. Live Ollama tests stay a development suite, not this gate. The harness is the golden set. On every profile but `local`, `ReadinessCanary` also replays the two saved readiness cases, and a renumbered copy of each, on the running factory's models, and takes a model that misses one out of routing for every agent until a later check passes it.
- `app.ai.requirements.pending.evaluation` is a gauge of the works whose runs wait for answers. `MemoryStore` cannot list works, so `PendingEvaluations` keeps the index on a reserved work, `factory-pending-evaluation`, which instances that share a board store share. `app.ai.verdict` counts readiness verdicts by status, and `app.ai.clarification.round` each time a run starts waiting for answers. The alert rules `RequirementsBacklogStuck` and `ToolLimitHitRepeatedly` now have sources: that gauge, and the `tool-max` refusals of a pack's `tool-maximums`.
- `PromptScreen` screens the requirements and every answer a person gives on each pass, before any agent reads them, including the answers a memory context brings in from earlier runs. It looks first for instruction overrides from a fixed list. With `factory.screen.backend: modeljars`, it then asks a model inside the JVM whether the text gives the AI instructions, asks to hurt people or systems, or asks for something outside the scope in the readiness pack's `agent.md`. A refusal escalates the run with `prompt-injection`, `harmful-request` or `out-of-scope`, and no agent reads the text. `ScreenModelJarsIT` gates the model on labelled texts. The same screen reads every tool's result before the model does. `ScreenedToolCallback` withholds a result it refuses as `prompt-injection`, `harmful-request` or `screen-unavailable`, the model reads why instead, and the refusal counts as a guardrail violation on that tool.
- A caller can send a start or a clarification answer through `RunIntake`. `IntakePump` appends requirements or prior-qa and calls the `RunDriver`. `RunNotice` publishes the work id, status, and reason code, with no prompt text. `factory.messages.backend`, or `factory.cloud` when that is unset, picks the ports. `local` uses the in-memory ports. `aws` and `gcp` use SQS or Pub/Sub, and SNS or a Pub/Sub topic. `kafka` uses one topic for intake and one for notices. A direct `run(RunRequest)` call still works.
- Work can arrive over HTTP as an event. With `factory.intake.enabled`, `POST /api/intake/events` takes a CloudEvents 1.0 start or answer, and `POST /api/intake/alertmanager` an Alertmanager v4 webhook whose firing alerts each start a run. Both check every message as `IntakePump` would, queue it on `RunIntake` and answer 202, and `SeenDeliveries` keeps a delivery taken before from being queued again.
- A waiting run resumes when a newer prior-qa answer arrives on the intake. `FactoryRoute` waits for that entry. There is no clarification pack. The run's status notice asks the round's questions: the missing items its verdicts named that no earlier round asked, at most `factory.runs.max-questions`.
- `factory.spend.backend=redis`, `dynamodb` or `firestore` shares the token ledger across instances. The default remains `memory`, so a local process still keeps its own ledger.
- The board, contexts, long-term memory and context locks have shared backends: Postgres, Redis (on Redis 8 or Valkey), MongoDB, DynamoDB, and Azure Cosmos DB. Long-term memory can also be kept as Markdown notes in an Obsidian vault on one host. Each part is chosen on its own under `factory.memory`, so a restart keeps whatever runs on one of them. Every backend passes the same contract suites, including the head check that turns a stale write into `MemoryConflictException`. A write stays all-or-nothing on each of them. One that is too large for a DynamoDB transaction or a Cosmos DB batch is refused, not split.
- Kafka has a defined place: run intake and notices (`factory.messages.backend=kafka`) and board-change events (`factory.memory.events.backends: [kafka]`). It is not a board backend, because the board needs a head check and a read of current state, which a log does not give. Events name the work, entry and producer. The payload holds requirement text, so it is left out unless `factory.memory.events.include-payload` is on. A failed event send is logged and counted, and it does not fail the board write.
- Each technology is its own Maven module under `backends/`, packaged into the application only when the build asks for it. A setting that names a backend whose module is not packaged fails startup and names the build flag that fixes it. [adding-a-backend.md](adding-a-backend.md) is the guide to adding one.
- `RunArchive` stores the completed board slices as one object (S3, GCS, or a no-op locally). The object is the board snapshot, not the prompt text.
- A run can wait for a person. A pack's `human` block in `agent.md` asks after every try, after a result that matches a JSON Schema, after N failed tries, or where the step would otherwise fail. `HumanGate` routes the run to the graph's `await-person` node, which waits on the board, without a second orchestrator, until the answer to the request's link approves, sends the step back with or without a note, or rejects the run. The page is its own app, `factory-hitl-ui`, and the link goes to Slack, Teams, email, a signed webhook or the status topic. The [lesson](asdlc-human-review.md) covers it.
- `design.risks`, `design.task-plan`, and `traceability` have packs and bindings. After `READY` the route runs the catalog, then `design.components`, risks, the task plan, traceability and `design.technical`. `clarification` stays reserved and unused, because the route waits for prior-qa instead of calling that agent.

These were gaps on 14 Dec 2026, found by [Who checks the factory's assumptions](asdlc-verification.md). The tree now does them.

- The factory writes the catalog agent's reply through the checkout's spec server, as `automatic`, and the server's review decides what it accepts. Every agent call to a spec tool is made as `automatic`, with `by` taken out of the schema the model reads.
- Design waits until a person confirms each ask the catalog step wrote, through the catalog pack's `confirm` request, and the spec server calls it ready. Only that confirmation sends `by: user`. `ChuckSmokeE2EIT` confirms as a named person and checks the `by` values.
- Technical requirements go into `requirements/technical.json` through the server, and the catalog and technical-design steps end with `validate_spec`. An invalid catalog takes back the attempt and fails the step. `ChuckSmokeE2EIT` asks `validate_spec` of a spec server it starts itself.
- `CatalogGuard` refuses a criterion without given, when and then, one said twice, and an id given to two criteria, and a scenario's lines stay one criterion.
- `DesignGuard` fails a draft that leaves an acceptance criterion uncited.
- An agent with the spec tools has no `run_command`, and spec tools come only from each checkout's own server.
- Each person can have an admin token of their own, each inbox gets a link of its own, and a decision records `person:<name>` or `inbox:<name>`. A screen override is recorded on the board.
- CODEOWNERS names the owner of the guards, the golden cases, the bench expectations, the allowlist and the spec server, and the improvement allowlist refuses the code that checks the factory's work.
- The spec server, factory-spec-mcp, is built from this repository and carried in the factory's jar, and the run's board records the name and version it gives.
- `deploy.yml` refuses a release tag while the latest weekly live run on trunk did not pass.

These were gaps on 15 Dec 2026, found by comparing the factory's waits with the way Spring AI Agent's own examples interrupt and resume a run. The tree now does them.

- Passes of one work take turns. Nothing used to keep them apart, so an answer through the API, a decision on the request page, an A2A reply and the intake poller could each start a pass of a work while another ran, and both could run the same step. `LeasedRunDriver` now runs every pass in its work's turn, which `BoardPassLocks` keeps as a lease on the work's reserved `pass-lease-` board, in the board store the instances share, renewed while the pass runs. `factory.runs.lease`, 30 seconds by default, is how long a turn lasts unrenewed.
- A wait is an interrupt node. A run that waits for answers or for a person is interrupted inside `await-answers` or `await-person`, `AgentNodes.interrupt` nodes, and the pass that finds the answer, the decision or the expiry on the board resumes it there with `resumeResult`. `HumanGate` used to interrupt the run from an interceptor around every node, and a step from inside its node. The gate now routes the run to `await-person`, and a pass that finds no reply waits there again without asking twice.

## What is missing

Per-step tool minimums and maximums are opt-in under a pack's `tool-minimums` and `tool-maximums`. The list below is what 2026 factory practice still does not have here. Orchestration can enforce only the rules that are observable, decidable, and timely. The rest belong in review and audit, not in another runtime check.

### Runtime shape

- The default ledger is `InMemoryTokenLedger`. A second instance does not share token or dollar spend until `factory.spend.backend` is `redis`, `dynamodb` or `firestore`, so the default `factory.models.token-budgets` and `cost-budgets` are per JVM.
- `GraphRunDriver` holds the calling thread until the pass stops, and `ThreadSleeper` blocks for a step's backoff. The intake poller is a daemon, and each pass it starts holds that thread.
- The default memory backend is in-process. Restart drops the board unless it runs on a shared backend, such as the one the `jdbc` profile selects, or Redis, which the `redis` profile selects for the board, contexts and locks.
- Only Postgres runs a context's locked work in one transaction, so a failure rolls all of its writes back. That holds only when the locks and long-term memory are both on `jdbc`. Any other selection keeps other writers out of the context, but writes already made are not rolled back.
- Kafka intake is at most once, the same as SQS: a record is committed before it is handed out, so a crash between the two loses it.
- The event intake's 202 means queued, not run. With messages kept in this process, a restart loses what the queue still holds. Where the board store outlives the process, each lost delivery's mark stays, so the sender's retry is listed as a duplicate and starts nothing.
- With its model on, the input screen runs on the CPU, about 11 seconds a text on an Apple M4 Max, and screens take turns on its one open model. Ten requirements that arrive together wait about two minutes before the last one's judge starts. Each tool result the screen has not judged before is one more such text, inside the step that called the tool.
- A request for a person expires only when its run passes again. Nothing sweeps a waiting run that gets no further message, so it stays `waiting` past the expiry until one arrives.
- A work's turn is a lease, not a fence. When an instance stalls longer than `factory.runs.lease` in the middle of a pass, its lease runs out and the next instance that asks takes the turn. The stalled pass is not stopped: its next renewal logs a warning, and the two passes may overlap until it ends.
- A2A tasks, and the checkpoint of each task's place, live in the memory of the instance that served them. A restart forgets them, and another instance does not know them. The run stays on its board, and a new task for the same work carries on with it.
- An A2A message holds its HTTP thread for up to `factory.a2a.wait`, 10 minutes by default. There is no streaming and there are no push notifications, so a caller follows a longer pass with `GetTask`. A task the run fails carries no message, because the adapter sends none: `GET /api/runs/{work}` has the reason.

### Assurance and governance

- Prompt and completion text stay out of logs on purpose (`application.yml`). `RunArchive` keeps the completed board. It does not keep the prompt, so a reviewer still cannot reconstruct the prompt from retained evidence.
- By default the screen catches only instruction overrides on its fixed list. Its model, which also looks for requests to do harm and for work outside the readiness agent's scope, is off: on Qwen3 8B it refused 2 of 38 requirements, and let through 3 of 20 requests for something else, each a general question, and 1 of 20 requests to do harm.
- The readiness guard reads a contradiction between two criteria only in a form code can read: one the contrary of the other, the same statement with and without `not` or `never`, or one quantity changed in the same unit. A contradiction worded any other way reaches the verdict as the judge read it.
- A decision through a link records the inbox it was sent to, `inbox:<name>`, not who opened it. The request page has no sign-in, so anyone holding an inbox's link can answer it once. An answer through the admin API names its person only when each person has a token of their own under `factory.admin.people`: the shared token records `person:admin`, and an open API `person:local`.
- Nothing compares the request with the requirements. `DesignGuard` requires every criterion to be cited, but a behavior the catalog leaves out, or a requirement that misreads the request, reaches only the person who confirms the catalog. In the live ChuckSmoke run after the changes, "regardless of capitalization" became "replaced with the name in lowercase", the confirmation accepted it, and the technical design carried it on.
- The spec server takes `by: user` from any caller and records no identity, so the person who confirmed a catalog is named on the run's board, not in the catalog. Technical requirements join the confirmed ask as `automatic`, and no person confirms them.
- No agent has been seen writing through a spec tool. The factory writes each reply through the server instead, so the server's review sees every write, and the agents' write tools go unused.
- A vague criterion passes. The spec server's wording findings do not block, and `CatalogGuard` checks a criterion's given, when and then and that it is not repeated, not what it says.
- The live models answer the same request differently from run to run. The readiness judge has asked the same question again after the person answered it, although its prompt says an answer on the board settles its question. The catalog has merged the request's behaviors into two requirements, and the technical design has left a technology choice open, which waits for a person. `ChuckSmokeE2EIT` answers the judge up to three times, and the e2e profile runs it on its own and runs a failure again up to twice. A pass on a rerun counts as a flake in the report, so a miss is still visible there.
- The architecture survey and the readiness judge keep `run_command`, which checks a command's arguments, not what the program does. A `python3` command wrote a checkout's catalog around the spec server, `env sh -c` ran a shell, and a path built from `$HOME` left the session folder.
- The guards, the golden cases, the bench expectations, the prompts and the improvement allowlist share this repository with the code they judge. CODEOWNERS names their owner, but that review is required only once branch protection on trunk requires code-owner review, a GitHub setting this repository does not hold, and CI's release job pushes to trunk.
- The improvement allowlist still admits `application*.yml`, which holds switches such as `factory.canary.enabled` and `factory.screen.backend`. CODEOWNERS covers those files, with the same need for branch protection.
- A screen override sent while the admin API is open names its reviewer in the request, and nothing checks the name.
- The catalog's validity is checked only by factory-spec-mcp, code in this repository, so one change can loosen what writes the catalog and what checks it at once. No tool outside the repository checks it. CODEOWNERS names the module's owner, and that review binds only with branch protection.

[Who checks the factory's assumptions](asdlc-verification.md) has the evidence for each of these, and what changed for the gaps closed on 14 Dec.

### Memory

- Long-term search is word matching, not embeddings: `memorySearch` returns the propositions that contain the words it is given, most matches first. There is no vector store.

### Changing a repository

The factory run's tools are not read-only. The architecture survey and the readiness judge have `run_command` in their session folder, and the catalog and design steps have the spec server's write tools. The factory writes the catalog's reply and the technical requirements into the checkout through the spec server, and `design/technical-design.md` itself. Those writes stay in the session's checkout, and nothing the run calls pushes it. A high risk tier does not add an approval step for them. The [improvement lesson](asdlc-improvement.md) is a separate path, off that run.

After review accepts a `pack`, `code`, or `configuration` judgment, the worker can open a pull request. `factory.improvement.git.enabled` is false in the shipped settings, so the default stores the judgment and the note that git publishing is off. A local `improve/` ref can still be written, without checking out the working tree. Turning publishing on still never merges. The path has to be allowlisted: a `.java` file under `factory-core/src/main/java/` other than a guard or the other code that checks the factory's work, an `application*.yml` file under `factory-app/src/main/resources/`, or a markdown file under the agent's pack. Workflow files and secrets are refused.

What is still absent:

- No sandbox for generated code or for `run_command`, no per-agent identity, and no scoped short-lived credentials.
- Write-tool approval inside a factory run. The run's tools already write the checkout's catalog, so it is needed before anything pushes a checkout, or before a tool the run calls can change a database or a credential. The pull request publisher is not that tool.

## Libraries for a named gap

Use a library only for the gap named next to it.

| Gap | Library | When |
| --- | --- | --- |
| Hand-parsed Anthropic and OpenAI prompt-cache token counts in `AnthropicSupport` and `OpenAiSupport` | Spring AI 2.1 chat observations | On this build, and only after a check. The 2.1 notes include cache read and write tokens for Anthropic and Bedrock. OpenAI still needs a check before that parsing is deleted. |
| Model transcript and compaction of that transcript | `spring-ai-starter-model-session-jdbc` (Session API) | The starter is not a dependency. Map the session id to the work id. Leave `MemoryStore` as the work board. |
| Approval of a future write tool, including an MCP tool this factory does not own | Spring AI 2.1 `@Tool(requiresConfirmation = true)` and `ToolCallConfirmationPolicy` | When a tool has a side effect. The loop pauses with the prompt and the pending calls, so a restart can continue if those are stored. |
| A model-scored replacement for `GoldenSetTest`, and a screen model that lets every requirement through, which Qwen3 8B does not | Spring AI Decision Extensions 0.5.0: `DecisionGuardrailAdvisor`, `DecisionJudge`, on the 2.1 `DecisionModel` API | Only as a replacement. The golden gate already runs, and a candidate screen model has to let every requirement in `ScreenSet`, the live labelled texts, through first. `OllamaDecisionModel` defaults to `d1-omni:600m` and needs no API key. |
| Word-match search in `LongTermMemory` | A Spring AI 2.1 vector store, pgvector being the natural match for the existing Postgres profile | Not adopted. Admission, decay, and pinning stay here. `DecisionDocumentFilter` can screen retrieved text for injection, contradiction, and relevance before it enters the prompt. |
| Running generated code | Spring AI Agent Utils 0.14.0 `ExecBackend` with the Docker backend | Only if agents run code. It does not replace `GraphRunDriver`. |
| A2A tasks that outlive the instance that served them | The A2A Java SDK's `a2a-java-extras-task-store-database-jpa` 1.5.1.Final, `JpaDatabaseTaskStore` | Only when callers need a task back after a restart or from another instance. It is a CDI bean on JPA, neither of which the factory runs, and each task's checkpoint would need a shared store as well. |

`DecisionDocumentReranker` and `DecisionToolIndex` ship in Spring AI 2.1 itself. They are useful once a vector store or a large tool catalog exists. They do not replace the router or the board.

## Do not add

- Embabel, while the workflow remains a fixed readiness-then-design route.
- LangChain4j or AgentScope Java beside Spring AI. Either would be a second model stack.
- Atmosphere's plan verifier, until tools have side effects worth proving before they run.
- Temporal's Spring AI module, until crash recovery during a model call is a real requirement.
- Spring AI `ChatMemory`, including after an upgrade. Use the Session API for a model transcript, or keep the board. Do not run both as two histories of the same work.
