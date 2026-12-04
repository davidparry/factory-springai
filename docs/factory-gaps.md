# Factory gaps and the Embabel adoption

Advisory note for `factory-springai` on Embabel, after release 0.0.13. It records which hand-built pieces Embabel took over, where Embabel does the job differently from the code it replaced, what stays hand-built, and what a 2026 autonomous deployment still lacks.

Checked against the tree on 4 Dec 2026. The factory runs on Spring Boot 4.1.3, Spring AI 2.0.1 and Spring Modulith 2.1.3, the line Embabel agent 1.5.4 is built on, with Embabel's BOM (`com.embabel.agent:embabel-agent-dependencies` 1.5.4) and DICE 0.4.0 (`pom.xml`). 0.0.13 ran Spring Boot 4.2.0, Spring AI 2.1.0 and Spring Modulith 2.2.0. Moving down a minor line is what adopting Embabel costs, because Embabel ties its OpenAI client to Spring AI 2.0. Embabel brings the Kotlin 2.2 runtime with it. Java 25 stays.

Where Embabel solves a problem the factory had solved by hand, Embabel's way was taken, including where it behaves a little differently. Each difference is listed under the area it belongs to.

Sources for the outside comparison:

- [Embabel documentation](https://docs.embabel.com/)
- [Spring AI vs LangChain4j vs Embabel vs AgentScope Java](https://howtodoinjava.com/ai/java-ai-frameworks-compared/), versions checked 25 Oct 2026
- [Temporal Spring AI integration](https://docs.temporal.io/develop/java/integrations/spring-ai) (public preview)
- [Agent factory guardrails checklist](https://platformprotagonist.com/templates/agent-factory-guardrails-checklist/)
- [Responsible AI for agentic AI](https://aws.amazon.com/blogs/machine-learning/responsible-ai-for-agentic-ai-a-phased-roadmap-for-platform-and-application-teams/), AWS
- [Beyond task success](https://arxiv.org/abs/2604.19818) (evaluation, governance, orchestration, assurance)
- [Enterprise AI factory](https://adamwong.dev/research/enterprise-ai-factory)

## What Embabel does now

### The run

- One Embabel agent, `FactoryPass` in `adapter/pass`, is the pass. Its stages are `@State` records: screening, judging, waiting for answers, each design step, and the end states. Embabel's goal-oriented planner runs them on the `AgentPlatform` and plans again after every action. `EmbabelRuns` starts or resumes the process named after the work (`WorkIdProcessIds`) and runs it on the caller's thread until it ends or waits.
- A run's limits are an Embabel `Budget` of 40 actions, 600,000 tokens and 20 dollars (`factory.runs`), plus two `EarlyTerminationPolicy`s in `PassLimits`: the kill switch, and a 30-minute deadline that leaves out the time spent waiting for people. Embabel has no wall-clock limit of its own.
- A step's tries are Embabel action retries (`ActionQos`): 3 attempts, with a 1-second backoff that doubles up to 8 seconds (`factory.runs.retry`). Embabel's data binding asks again once, with what was wrong, when a reply fails its schema or its validation, so one failed try can cost two model calls.
- Differences:
  - The order comes from the stage types rather than a policy switch, and an escalation is a goal state.
  - One attempt budget per action replaces 0.0.13's separate budgets for transient, conflict and semantic failures. A write conflict is not retried: the snapshot store's version check refuses it.
  - A plan that cannot be traced fails the try and counts toward the step's `factory.runs.retry.max-attempts`, as any other failed try does.
  - A pack's `tries: N` rule holds only while N is at most `factory.runs.retry.max-attempts`, because a step gets no more tries than Embabel's action retry makes. 0.0.13 gave the step N tries whatever the retry settings said.

### Model calls

- Each step calls `ai.withLlm(role).rendering(template).createObject(type, model)`. The design guards are Jakarta `ConstraintValidator`s on the domain records (`DesignChecks`), so a reply that breaks one takes Embabel's validation retry. `ReadinessGuard` stays a domain function the readiness action calls, because it rewrites a verdict rather than refusing it: a `READY` that cites no acceptance criterion becomes `NEEDS_CLARIFICATION`.
- Models are Embabel `LlmService`s for Anthropic, OpenAI, Ollama and the ModelJars model in the JVM. `ModelServices` builds them in conditional configuration rather than Embabel's starters, so a stack without a provider's key still starts.
- A role is an agent's id or a model role's name. `FactoryRoleResolver`, Embabel's per-call `RoleResolver`, answers with the first candidate that is neither cooling down (`ModelCooldowns`, fed by `ModelEvents`) nor over a spend budget.
- Anthropic prompt caching and thinking are Embabel's options. Ollama's silent truncation is checked before the call instead of after: `RoleStepModels` runs Embabel's `TokenBudgetGuardRail`, counting with JTokkit, against the model's `max-prompt-tokens` or its Ollama window less its reply.
- Differences:
  - Failover happens on Embabel's action retry. The failing call fails, and the retry reaches the next model.
  - The `CHEAPEST` and `BEST_FIT` strategies and the `allowed` list are gone. A role tries its models in the configured order.
  - When every candidate is passed over, the first one still within its budgets is called anyway, and its failure is the step's. When every candidate has used up a budget, `SpendGuardRail`, an Embabel guardrail, refuses the call before it is sent, and the step fails as `budget`.
  - Startup no longer asks providers for their limits. The configured windows are what the check uses.
  - Embabel cancels a model call that runs longer than `embabel.agent.platform.llm-operations.prompts.default-timeout`, its tool calls included, and the try fails. Embabel's default is 60 seconds, less than the judge inside the JVM takes for some reviews on a CPU, or a design draft that calls tools on Ollama or thinks at length on Claude, so the factory sets 5 minutes. Three tries at that, with their pauses, still end inside the 30-minute run (`RetryBudgetTest`). 0.0.13 had no limit over a whole call: each provider's client timed out on its own, at 120 seconds. Embabel's Anthropic and OpenAI clients read for up to 10 minutes, so the 5 minutes is what bounds them now.
  - Ollama's client sends each request once, where 0.0.13 let Spring AI retry it once (`spring.ai.retry.max-attempts`). The step's retry, Embabel's, is the only one. Spring AI's own default would try a down Ollama ten times, inside one try. The client is still built on Boot's `RestClient.Builder` (`spring-boot-starter-restclient`), so `spring.http.clients` gives it 2 seconds to connect and 120 seconds to read.
  - The factory builds its Ollama models itself, so it reads `spring.ai.ollama.chat.think`, which Spring AI's Ollama starter read in 0.0.13, and gives it to each model whose own `think` is unset. It is `false`, as it was then: Ollama lets a thinking model think unless told otherwise, and the thinking counts against `max-tokens`. Without it, design's model on Ollama in `ReviewOllamaIT` thought before every call and answered some task plans and drafts with nothing. The judge's profiles set `think: true` on its own model.
  - An `Error` thrown inside a model call counts as an unknown failure.
  - `ReadinessGuard`'s downgrade counts no guardrail violation.

### Packs and prompts

- A pack is the front matter of `agents/<id>/agent.md` (model role, LLM options, tools, tool minimums, `long-term`, scope and the `human` block) and the Jinja template `prompts/<id>.jinja`. `AgentPacks` loads them, and Embabel renders the template with the action's typed inputs. A pack may also have a system template, `prompts/<id>.system.jinja`, which Embabel renders from the same inputs and sends as the system prompt (`withSystemPrompt`). Readiness has one, which holds its rules.
- Differences:
  - A template that does not render fails at render, not at a pack check. The improvement loop drafts changes to templates rather than to pack markdown. Embabel's Agent Skills are not used, because readiness runs without tools on the judge in the JVM.
  - Embabel sends one system message: the step's prompt contributors, such as the current date, the system template and long-term memory, then the reply's format instructions and JSON schema. The template is the user message. In 0.0.13 an agent's `system.md` and its skills were the system message, and the user message held its memories and the task, with the format instructions after them. With readiness's rules in its user message, Qwen3 8B on Ollama called the story without a retention period READY, where the golden set needs NEEDS_CLARIFICATION (`ReviewOllamaIT`). The same model inside the JVM thought through its 2,048 tokens without answering (`ReviewModelJarsIT`). Its rules are now its system template, with the ambiguity rule under the heading 0.0.13 gave its skill, `## Skill: Ambiguity default`. The design and improvement packs keep their rules in their templates.
  - Embabel puts the current date at the head of every prompt. A step on the decision role leaves it out: `AgentPack.runner` gives Embabel an empty contribution in the date's role, and Embabel keeps one contribution per role and drops an empty one. The judge runs at temperature zero so that the same requirements get the same verdict, and the date changed its prompt every day. Inside the JVM, the readiness prompt dated 4 Dec 2026 called the story without a retention period READY, and the same prompt dated 3, 5 or 6 Dec called it NEEDS_CLARIFICATION. Without the date, the judge got all three golden cases right, inside the JVM and on Ollama. The design steps keep Embabel's date.

### Tools and MCP

- In-process tools are `@LlmTool` methods (`BoardTools`) that read the blackboard of the process they run in. MCP tools come from Spring AI's MCP client as Embabel tools. `FactoryMcpMeta` is Embabel's `ToolCallContextMcpMetaConverter`, so only allowlisted keys of the tool-call context travel as MCP `_meta`.
- `CountedTool` and `GuardedMcpTool` cap each tool at 5 calls a step and record each call. Embabel's tool loop caps a step at 20 iterations, and `ToolResultTruncatingTransformer` cuts a tool's result to 1,000 tokens.
- Differences: an unmet tool minimum is not nudged; the try fails and is retried. A tool's exception goes back to the model as the tool's result, except Embabel's control-flow signals, which end the try.

### Spend

- `SpendLedger` adds each call's tokens and cost, as Embabel reports them once the call returns, to minute, day and month windows in the shared `SpendStore` (in memory, Redis, DynamoDB or Firestore), per model and per agent on a model. Embabel prices each call per token, from `factory.models.<model>.prices`.
- Differences:
  - There is no estimate before a call. The call that crosses a limit is paid for, and the next one moves to another model, or is refused when the role has none left.
  - Embabel prices the prompt tokens the provider reports, so Anthropic's cache reads and writes cost nothing in the ledger.
  - A model with no prices costs nothing. Startup fails when a budget names such a model.

### Run state and contexts

- A run is an Embabel agent process. Its blackboard holds typed records: the requirements, answers, verdicts, design records, step attempts and requests for people. `PersistentAgentProcessRepository` keeps it in an `AgentProcessSnapshotStore` at Embabel's `LIFECYCLE` checkpoints, which are when the process waits and when it ends.
- Every backend kept its store: Postgres through `embabel-agent-starter-jdbc` and the `V2__embabel.sql` migration, Redis, MongoDB, Cosmos DB, DynamoDB, and in memory. `CheckedSnapshots` refuses a save older than the one stored.
- Memory contexts are Embabel `Context`s behind its `ContextRepository` SPI, on the same backends. A run reads the contexts it names when it starts. Once it completes, `ContextPromotion` copies the answers people gave it into each of them, with a versioned save that `ContextUpdates` retries.
- `RunLocks` serialises one node's work on one run. Across nodes, the snapshot store's versioned save refuses the second writer.
- Differences:
  - A run stopped before it ever waited starts again from the beginning. One that waited resumes from its last snapshot.
  - Each waiting process holds one pending request. A snapshot write is not part of a transaction with anything else.
  - There are no lease locks. Two nodes can run the same work's step at once, and the second save is refused.
  - A context holds factory types only, and refuses to read anything else back.

### People

- A request for a person and the readiness questions are Embabel `Awaitable`s (`PersonRequest` and `QuestionsRequest`). The process goes `WAITING`, the snapshot keeps it across a restart, and `AgentProcessWaitingEvent` sends the notice through `InboxNotifier`. An answer on the request page or on `POST /api/runs/{work}/answers` resumes it through `HumanDesk`.
- Embabel waits have no deadline, so `WaitSweeper` runs every minute (`factory.hitl.sweep-every`) and resumes each run whose request expired, which escalates the run. In 0.0.13 a request expired only when its run passed again.

### Long-term memory

- Long-term memory is DICE: `Proposition`s with confidence, decay and importance, in a DICE `PropositionRepository` (`StoredPropositionRepository`) that each backend extends: Postgres, Redis, MongoDB, Cosmos DB, DynamoDB and the Obsidian vault.
- `AnswerProposer` and `DecisionProposer` turn a completed run's answers and decisions into propositions, at importance 0.8 and 0.5. `LongTermLearning` asks DICE's reviser, on the decision role, whether each one is new, reinforces one the context holds or contradicts it. `DreamLoop` runs DICE's passes on a context once 10 propositions there have changed. `LongTermStepMemory` gives a step the 5 nearest.
- Search is vector similarity on all-MiniLM-L6-v2, run in the JVM by `embabel-agent-starter-onnx`, which downloads the model into `~/.embabel/models` on its first start. Without an embedding model, memory search matches words, as 0.0.13's did.
- Differences: revision is a model's judgment, where 0.0.13's admission gates were rules. When the reviser fails, the proposition is saved as offered. DICE's decay replaces the old one, and nothing is deleted.

### The input screen

- The screen is an Embabel decision spec of three choice questions (`ScreenQuestions`), asked of the decision service on the `screen` role. `factory.screen.backend` picks the service: `phrases` (`PhraseDecisions`, the fixed list of instruction overrides), `modeljars` (`ModelJarsDecisions`, Qwen3 8B in the JVM) or `llm` (Embabel's model-backed decision service on `embabel.models.decision.roles.screen`).
- A service that fails or cannot decide refuses the text with `screen-unavailable`. `ScreenOverride` lets a named reviewer allow a refused text.
- Differences: `phrases` is one of the three modes, not a first pass before the others, so `modeljars` and `llm` do not consult the list. Embabel's decision API is experimental.

### Improvement

- `ImprovementAgent` is an Embabel agent. It triages, then drafts and reviews in a `RepeatUntilAcceptable` loop of at most two drafts, each step on its pack's role and template. `ReplayRecorder` records a pass's model, tool and screen calls from Embabel's events.
- Once a draft is accepted, or both drafts are rejected, Embabel 1.5.4's planner can choose drafting again over consolidating the best draft, because both cost nothing. Left alone, the loop would return a fresh draft that no review saw. The draft step therefore returns the best reviewed draft at that point without asking the model. `ImprovementAgentTest` runs the agent on the platform and counts the model calls.
- Difference: the replay holds only replies that came back.

### Observability

- `embabel-agent-starter-observability` adds Embabel's spans, Micrometer meters and the `embabel.agent.run_id` log key, with message content kept out of spans.
- `FactoryMeters`, `PassEvents`, `BoardEventPublisher` and `ModelEvents` are `AgenticEventListener`s. They keep the factory's own `app.ai.*` meters, the notices, the archive and the Kafka board events. `MetricTagGuard` keeps tag values bounded. The Prometheus rules in `ops/prometheus/rules/guardrails.yml` and their promtool tests read the new names.
- Embabel's platform puts the bindings a process is created with straight onto its blackboard, with no event, so the board events would leave out a run's requirements. `EmbabelRuns` binds them through the process once it is created, where every listener hears them, and `RunEventsTest` checks it.

### Tests

- Cucumber, the golden cases and the pass tests run the real Embabel platform on `ScriptedChatModel`, registered as an `LlmService` under each role, so malformed replies and provider failures are still scripted. `ScreeningActionTest` runs one action on Embabel's `FakeOperationContext`, without a process.
- The contract suites in `factory-test-contracts` hold every backend's snapshot store, context repository and proposition repository to the same behaviour.
- `ArchitectureTest` keeps `com.embabel..` out of the domain and lets only adapters, configuration and observability reach it. The Embabel code sits in the adapter package for its concern (`adapter.pass`, `adapter.llm`, `adapter.tools`, `adapter.screen`, `adapter.longterm`, `adapter.memory`) rather than in one `adapter.embabel` package.
- Gone with the code they tested: the startup limits probe and its live suites (`LocalLimitsCheckIT`, `ModelLimitsOllamaIT`, `DisabledModelOllamaIT` and `PinnedBuildOllamaIT`), the routing-strategy scenario (`RoutingScenarioOllamaIT`), and the E2E scenario where a skipped tool was nudged. The live suites call steps outside a run through Embabel's `Ai` (`LiveSteps`). `PackagedJarIT` checks Embabel's startup gate rather than a model health check. The mixed-backend boot and the `mix` stack put contexts on Redis where they had put locks.

## Pinned because they are young

These stay at the versions above and move only with a full run of the validation book.

- DICE 0.4.0, which is incubating.
- Embabel's decision specs and decision services, marked experimental, which the screen and long-term revision use.
- `embabel-agent-starter-onnx`, which downloads its model on its first start. CI caches `~/.embabel/models`.
- Embabel's test fakes. `FakeOperationContext` ships in `embabel-agent-api`, so the `embabel-agent-test` artifact is not a dependency.

## Kept hand-built

Embabel has no answer for these.

- The API and both UIs. `RunController`, `HitlController`, `AdminController`, `ContextAdminController`, `GovernanceController`, `HumanRequestController`, `ScreenOverrideController` and `PrometheusController` keep their JSON, now read from Embabel's processes. The token filters, `factory-admin-ui` and `factory-hitl-ui` stay.
- Intake, notices, the archive and secrets: `IntakePump`, the SQS and SNS, Pub/Sub and Kafka adapters, the S3 and GCS archive, and the AWS and GCP secret readers. The pump starts Embabel processes.
- The human channels: Slack, Teams, email, a signed webhook, the status topic and the in-memory inbox, the request page and its signed links.
- The domain's value types and policy: the readiness and design records, golden cases, human-review rules, `ReasonCode`, `RunStatus` (the API's view of Embabel's process states), `KillSwitch`, `RiskTier`, the run owner and the improvement types. The domain does not import Embabel.
- Backend selection and packaging, the coverage gate (95% of lines and 85% of branches per module, 90% of lines per class), the book, the 15 E2E stacks, CI and `ops/`.
- The `ChatMemoryAutoConfiguration` exclusion. The blackboard is the run's history.

## Not adopted from Embabel

- The Utility, Hybrid and Supervisor planners, and autonomy. They choose the order themselves, and the pass's order is policy that has to stay auditable.
- The process endpoints in `embabel-agent-webmvc`, the shell, A2A and the MCP server. They would bypass the run and admin token filters, and both UIs use the factory's API.

## What is missing

Per-step tool minimums are opt-in under a pack's `tool-minimums`. The list below is what 2026 factory practice still does not have here. Orchestration can enforce only the rules that are observable, decidable, and timely. The rest belong in review and audit, not in another runtime check.

### Runtime shape

- The default spend store is in memory. A second instance does not share token or dollar spend until `factory.spend.backend` is `redis`, `dynamodb` or `firestore`, so the default budgets are per JVM.
- A pass runs on the thread that started or resumed it, and Embabel's retry backoff sleeps on that thread. The `cloudfoundry` profile turns on virtual threads, so a container's one or two CPUs do not queue requests behind passes. The other profiles leave them off.
- The default snapshot and context stores are in memory. A restart drops runs unless they are on a shared backend, such as the one the `jdbc` or `redis` profile selects.
- Snapshots are written when a run waits and when it ends. A crash in the middle of a pass repeats the pass from its last snapshot, model calls included.
- Kafka intake is at most once, the same as SQS: a record is committed before it is handed out, so a crash between the two loses it.
- With its model on, the input screen runs on the CPU, about 11 seconds a text on an Apple M4 Max, and screens take turns on its one open model.

### Assurance and governance

- Prompt and completion text stay out of logs and spans on purpose. `RunArchive` keeps the completed blackboard, not the prompt, so a reviewer still cannot reconstruct the prompt from retained evidence.
- By default the screen catches only instruction overrides on its fixed list. Its model, which also looks for requests to do harm and for work outside the readiness agent's scope, is off. On the decision service, Qwen3 8B refused 2 of 38 requirements, and let through 3 of 20 requests for something else and 1 of 20 requests to do harm, the same as on 0.0.13's screen, in both runs of `ScreenModelJarsIT` on 3 Dec 2026. The [test report](test-report.md#the-input-screen) has the texts.
- A person's decision records what was decided and when, not who decided. The request page has no sign-in, so anyone holding the link can answer it once. Only the channel or list the link goes to limits who that is.

### Changing a repository

The factory run's tools stay read-only: the `board` tool and the long-term memory search that a pack's `long-term` reference adds. A high risk tier does not add an approval step for those tools. The [improvement lesson](asdlc-improvement.md) is a separate path, off that run.

After review accepts a `pack`, `code`, or `configuration` judgment, the worker can open a pull request. `factory.improvement.git.enabled` is false in the shipped settings, so the default stores the judgment and the note that git publishing is off. A local `improve/` ref can still be written, without checking out the working tree. Turning publishing on still never merges. The path has to be allowlisted: a `.java` file under `factory-core/src/main/java/`, an `application*.yml` file under `factory-app/src/main/resources/`, or a `.jinja` template under `factory-core/src/main/resources/prompts/`. Workflow files, secrets and a pack's `agent.md`, which holds the rules that ask a person, are refused.

What is still absent:

- No sandbox for generated code, no per-agent identity, and no scoped short-lived credentials.
- Write-tool approval inside a factory run. That becomes necessary when a tool the run itself calls can change a repository, a database, or a credential. The pull request publisher is not that tool.

## Libraries for a named gap

Use a library only for the gap named next to it.

| Gap | Library | When |
| --- | --- | --- |
| Approval of a future write tool, including an MCP tool this factory does not own | Embabel's `ConfirmationRequest`, an `Awaitable` like the factory's requests for people | When a tool has a side effect. The process waits, and its snapshot keeps the pending call. |
| A screen model that lets every requirement through, which Qwen3 8B does not | Another model behind the `screen` decision role | Only after it lets every requirement in `ScreenSet`, the live labelled texts, through. |
| Running generated code | A container sandbox outside the run | Only if agents run code. |
| Crash recovery in the middle of a model call | Temporal's `io.temporal:spring-ai` module (public preview) | Only when a pass must survive a crash between snapshots. Between them, the snapshot is already the resume record. |

The Spring AI 2.1 types 0.0.13 named here, `FinishReasonCategory`, `ToolCallConfirmationPolicy`, the Session API and the Decision Extensions on 2.1's `DecisionModel`, are not on this build. They come back into reach when Embabel moves to Spring AI 2.1.

## Do not add

- A second orchestrator beside Embabel, such as Spring AI Agent or a Temporal workflow around the pass, until crash recovery during a model call is a real requirement.
- LangChain4j or AgentScope Java beside Spring AI. Either would be a second model stack.
- Atmosphere's plan verifier, until tools have side effects worth proving before they run.
- Spring AI `ChatMemory`. The blackboard is the history, and running both would keep two histories of the same work.
