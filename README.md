![](docs/site/assets/logo.svg)

# factory-springai

[![CI](https://github.com/davidparry/factory-springai/actions/workflows/ci.yml/badge.svg?branch=trunk)](https://github.com/davidparry/factory-springai/actions/workflows/ci.yml)
[![Pages](https://github.com/davidparry/factory-springai/actions/workflows/pages.yml/badge.svg?branch=trunk)](https://github.com/davidparry/factory-springai/actions/workflows/pages.yml)

Guarded LLM factory with observability. JDK 25. Docker is required for the container tests. The project site is [davidparry.github.io/factory-springai](https://davidparry.github.io/factory-springai/), and it publishes this README with the rest of the [book](#reading-the-docs-as-a-book).

> [!NOTE]
> **Runs on Spring AI Agent 0.8.0.** Each run's pass is a [Spring AI Agent](https://spring.io/blog/2026/12/03/spring-ai-agent-announcement) graph that saves a checkpoint after every node, the improvement pass's triage, draft and review are its subagents, and its A2A server lets another agent call the factory. [Built on Spring AI Agent](#built-on-spring-ai-agent) describes that pass.

A caller posts the requirements. The screen reads them, the survey records the checkout, and an assured run reviews security at baseline, alternatives, design, code and acceptance, selecting among the first component options. Readiness judges the requirements, the catalog writes them, and a person confirms them before design. For a testable checkout, the factory then goes from architect-approved RED tests to verified delivery. Delivery applies scoped production Java changes, runs deterministic build and coverage checks, reviews the applied code, checks the change with an independent judge, and requires final architecture approval of the same candidate. After acceptance, a verified delivery marks this run's requirements implemented. The finished change stays in the run's checkout. [The agentic lifecycle](docs/asdlc.md) walks that chain from the first requirement to the finished project. [Delivering a verified change](docs/asdlc-delivery.md) explains the evidence and why unavailable verification cannot complete delivery.

## Running it

```bash
mvn -B clean package -Pall-modules -DskipTests
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local
```

This keeps every memory part in process memory, so nothing else needs to run. The two flags let the judge run inside the JVM, as [The judge inside the JVM](#the-judge-inside-the-jvm) explains. [docs/running-configurations.md](docs/running-configurations.md) runs each configuration: memory in Postgres, short-term memory in Redis or Valkey, long-term memory in an Obsidian vault, and their combinations, with the services each one needs and how to reset them. [docs/cloud-foundry.md](docs/cloud-foundry.md) deploys it to Cloud Foundry on GCP, Azure, or AWS, and `ops/cloudfoundry/local/run.sh` runs that setup on a laptop.

### Try it on your machine

The command above is the in-process profile. This command starts Postgres, Redis, MongoDB and Kafka, builds the jar with every module, runs it on `local`, `jdbc` and `redis` with Kafka for messages, and starts the admin UI:

```bash
ops/local/try.sh
```

Open http://localhost:5173 and leave the Admin token box empty. The `local` profile leaves the admin API open. `ops/local/try.sh down` stops the app, the UI and the containers and keeps their data. `ops/local/try.sh down -v` deletes the boards, the propositions and the improvement replays.

This is the path for a person trying a run, the admin pages, and the memory that survives a restart. The [end-to-end suite](#end-to-end-one-suite-per-stack) is a separate path: it starts its own containers and is how the tests cover each stack.

One component uses one backend. The combination below keeps the board, contexts, locks, long-term memory and the improvement replay in Postgres, then moves the board, contexts and locks to Redis. Kafka carries the work you send in and the status notices that come back. MongoDB and the Obsidian vault are the other local stores, and each replaces the part you point at it.

Run ids and proposition ids are GUIDs the factory assigns. A work id and a context id stay the strings you send, such as `REQ-1` and `product:billing`, so later messages can name the same work. The Postgres schema is `V1__memory.sql` and the migrations after it, which only add to it, so a volume created from the current V1 takes them in place. A volume created from an older V1 will not migrate; drop it and let Flyway create the tables again, as the reset command below does.

The same run, one step at a time:

```bash
docker compose -f ops/local/compose.yaml up -d
mvn -B package -Pall-modules -DskipTests -DskipITs
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar \
  --spring.profiles.active=local,jdbc,redis \
  --factory.messages.backend=kafka \
  --spring.kafka.bootstrap-servers=localhost:9092
```

`ops/local/compose.yaml` starts Postgres 18.1 on port 5432 (database, user and password `factory`), Redis 8.6 with append-only persistence on port 6379, MongoDB 8.2 as the replica set `rs0` on port 27017, and Kafka 4.2 on port 9092. Wait until `docker compose -f ops/local/compose.yaml ps` shows MongoDB healthy before a run that uses it; a standalone MongoDB refuses every write. The `local` profile leaves the admin API open, and `/actuator/metrics` and `/actuator/prometheus` with it. `curl -s localhost:8080/actuator/info` reports each component's backend, and `curl -s localhost:8080/actuator/health` includes `db` and `redis`.

Send a requirement on the `factory-runs` topic, then read the status notices on `factory-run-status`. [Giving it work](docs/running-configurations.md#giving-it-work) has the record and the console producer. A run calls models: design uses Claude when `ANTHROPIC_API_KEY` is set and otherwise Ollama, reviewers use OpenAI `gpt-6.1-sol` on the Responses API when `OPENAI_API_KEY` is set, and the judge runs inside the JVM. The first judge call downloads about 5 GB of weights.

The admin UI reads the same API. `ops/local/try.sh` serves it at http://localhost:5173. To start the page yourself, with the application on port 8080:

```bash
cd factory-admin-ui
npm install
npm run dev
```

Open `http://localhost:5173`. The dev server proxies `/api` to `http://127.0.0.1:8080`. Run pages and proposition links show the GUIDs. Leave the token box empty while the `local` profile is active and every inbox is a `memory` one. Outside that profile, or once an inbox sends notices outside the process, set `factory.admin.token` and type the same value in the box. To have each answer, new link and screen override name its person, give each person a token of their own under `factory.admin.people.<name>` (`FACTORY_ADMIN_PEOPLE_<NAME>`) instead or as well: the decision then records `person:<name>`, the shared token `person:admin`, and an open API `person:local`.

The Prometheus tab charts every series and alert in the store. The Cloud Foundry laptop stack publishes Prometheus on host port 19090 by default, scrapes `/actuator/prometheus` every 5 seconds, and keeps the samples for 15 days on its own volume. Outside the `local` profile that scrape sends the admin token, or `factory.metrics.token` when that is set. The launcher points `factory.prometheus.url` at that server. On a cloud foundation the tab stays empty until `FACTORY_PROMETHEUS_URL` names a Prometheus that scrapes the app.

**Long-term memory in MongoDB.** Build with `-Pall-modules` as above, leave the compose stack up, and select MongoDB for every memory part while Redis keeps the locks and Kafka keeps the messages:

```bash
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar \
  --spring.profiles.active=local,redis \
  --factory.memory.backend=mongodb \
  --spring.mongodb.uri=mongodb://localhost:27017/factory?replicaSet=rs0 \
  --factory.messages.backend=kafka \
  --spring.kafka.bootstrap-servers=localhost:9092
```

The improvement replay stays in the process on this command, because only the `jdbc` profile moves it to Postgres. Add `jdbc` and keep `factory.memory.backend=mongodb` when the replay should survive a restart and memory should stay on MongoDB. How that replay is judged, and when a pull request can open, is [Judging a stopped pass](docs/asdlc-improvement.md).

**Long-term memory in a vault.** `mkdir -p ~/factory-vault` and add the `obsidian` profile: `--spring.profiles.active=local,jdbc,redis,obsidian`. Notes are Markdown files named by the proposition's GUID. [Working with the vault](docs/running-configurations.md#working-with-the-vault) says what you can edit.

**Valkey, cloud emulators and one profile at a time.** To run Valkey instead of Redis, stop the Redis container and start Valkey on port 6379 as [Redis or Valkey](docs/running-configurations.md#redis-or-valkey) shows; the profile stays `redis`. AWS, GCP, DynamoDB, Firestore and Cosmos need the settings in [What each technology needs](#what-each-technology-needs). [docs/running-configurations.md](docs/running-configurations.md) starts each memory profile on its own and shows the backends `/actuator/info` reports.

To start over, stop the application and drop the volumes. This deletes the boards, the propositions and the improvement replays:

```bash
ops/local/try.sh down -v
```

## Built on Spring AI Agent

[Spring AI Agent](https://spring.io/blog/2026/12/03/spring-ai-agent-announcement) is an experimental project on Spring AI 2.1. It puts a run around agents, walks graphs of typed nodes, resumes a run from its checkpoints and serves an agent over A2A. The factory runs on its 0.8.0 release, and the [component catalog](docs/component-catalog.md#spring-ai-agent-080) lists each of its types the factory calls.

- A run's pass walks a graph. `GraphRunDriver` drives `FactoryGraph`, whose nodes are the factory's steps and whose edges the human gate, then `FactoryRoute`, pick from the board after every node. The kill switch, each step's limits and compaction run around every node as interceptors. `RunLifecycleHook` keeps the run's status, and `ScreenHook` screens the text when a pass starts.
- Spring AI Agent saves a checkpoint after each node, and `BoardCheckpointStore` keeps it in the work's `checkpoints` slice. A pass after a restart resumes after the last node that completed, on whichever process reads the board next.
- A run that waits for answers or for a person is interrupted at an `AgentNodes.interrupt` node, not failed. The pass that finds the answer, the decision or the expiry on the board resumes it inside that node with `resumeResult`, and a pass that finds none leaves it waiting without asking again.
- The improvement pass is a graph too. `GraphImprovementWorkflow`'s triage, draft and review are Spring AI Agent `ChatClientAgent` subagents, each isolated with only its own request.
- With `factory.a2a.enabled`, its A2A server makes a run a task, as [Serving other agents over A2A](#serving-other-agents-over-a2a) explains.

## Modules

The repository is one Maven build. `factory-core` holds the domain, its ports, the in-memory and local adapters, and backend selection; it imports no store, broker or cloud SDK. The domain's ten packages are Spring Modulith application modules, each declaring the modules it may depend on; [docs/domain-modules.md](docs/domain-modules.md) draws them. Each technology's adapters live in their own module under `backends/`. `factory-app` is the Spring Boot application, and it packages core together with the modules you choose.

| Module | Backends it provides |
| --- | --- |
| `factory-core` | `memory` for every memory part and for spend; `local` for messages, archive and secrets; `phrases` for the input screen |
| `backends/factory-jdbc` | `jdbc` (Postgres) for every memory part |
| `backends/factory-aws` | `aws` (SQS, SNS, S3, Secrets Manager) for messages, archive and secrets; `dynamodb` for every memory part and for spend |
| `backends/factory-gcp` | `gcp` (Pub/Sub, Cloud Storage, Secret Manager) for messages, archive and secrets; `firestore` for spend |
| `backends/factory-kafka` | `kafka` for messages and board events |
| `backends/factory-redis` | `redis` (Redis 8 or Valkey 9.2) for every memory part and for spend |
| `backends/factory-mongodb` | `mongodb` for every memory part |
| `backends/factory-azure` | `cosmos` (Azure Cosmos DB) for every memory part |
| `backends/factory-obsidian` | `obsidian` (an Obsidian vault folder of Markdown notes) for long-term memory and episodes only |
| `backends/factory-modeljars` | `modeljars` for the input screen, and the `modeljars` model provider, which runs the judge inside the JVM |

The memory parts are the board, contexts, long-term memory and context locks. Every module that keeps memory keeps episodes too. `factory-test-contracts` holds the contract suites every backend must pass and the architecture rules every module runs. It is a test dependency only. To add a technology, follow [docs/adding-a-backend.md](docs/adding-a-backend.md).

## Choosing modules at build time

`factory-app` packages `jdbc`, `aws`, `gcp` and `modeljars` by default. `-Dwith-<name>` adds a module, `-Dwithout-<name>` drops a default one, and `-Pall-modules` packages every module:

```bash
mvn package -Dwith-kafka -Dwith-redis       # the defaults plus Kafka and Redis
mvn package -Dwith-redis -Dwith-obsidian    # the defaults plus Redis and the Obsidian vault
mvn package -Dwithout-gcp -Dwith-mongodb    # no GCP, plus MongoDB
mvn package -Dwithout-modeljars             # no judge inside the JVM, as Cloud Foundry builds it
mvn package -Pall-modules                   # every module, as CI builds it
```

The flags only decide what goes into the application jar. Every module is still compiled and tested.

If a setting names a backend whose module is not packaged, startup stops before any bean is built, and the message says how to fix it. With the default modules:

```text
Description:

factory.memory.backend is 'mongodb' but no packaged module provides it (packaged: aws, gcp, jdbc, modeljars).

Action:

Build factory-app with -Dwith-mongodb, or set factory.memory.backend to memory, dynamodb or jdbc.
```

A module that is packaged but not selected stays idle. Its Spring Boot auto-configuration, such as the DataSource and Flyway for `jdbc`, is left out, so it opens no connection and reports no health.

## The judge inside the JVM

The `decision` model judges whether requirements are ready to design. A separate read-only agent also uses it to validate the applied implementation against the confirmed requirements; it cannot declare the build GREEN. By default it is Qwen3 8B with its thinking on, and `backends/factory-modeljars` runs it inside the application's JVM with ModelJars. A ModelJars marker is a small Maven artifact that names a GGUF model and pins its weights by SHA-256. The Integrallis models engine under ModelJars runs those weights on the CPU through the JDK's Vector API, so the judge needs neither Ollama nor an API key. It needs these instead:

- **Two JVM flags.** Start java with `--add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED`, as every command in these docs does, or put them in `JDK_JAVA_OPTIONS`. Without them, startup stops and names them. With them, the JVM warns that it uses an incubator module, which is expected.
- **A download on first use.** The first call to the model downloads the weights, 5 GB for Qwen3 8B, into `~/.modeljars/cache` and checks their SHA-256. After that, the cached model opens in a second or two.
- **Time and memory.** The judge runs on the CPU only, so it is slower than Ollama on a Mac's GPU. On an Apple M4 Max, a review takes 30 to 50 seconds, and the process holds about 6.5 GB while the model is open. The module adds about 65 MB to the jar. `factory.modeljars.calls-per-model` (default 1) sets how many calls are let onto one open model at a time, and the rest wait their turn in the order they came. ModelJars itself runs one call at a time on an open model, so a higher value only moves the wait inside ModelJars.

The `ollama-judge` profile puts the judge on Ollama's `qwen3:8b-q4_K_M` instead, Ollama's build of the same model, and a jar built with `-Dwithout-modeljars` needs it. Cloud Foundry builds without the module and keeps the judge on Ollama. The tests keep it there too, because they script the Ollama judge.

A judge is named by its marker's full Maven coordinate, in `factory.models.decision.model` and in `factory.models.allowed`. `models/profiles.yml` holds a profile for each marker the module packages, with the digest of its weights. A model may judge only after it passes the golden set in `ReviewModelJarsIT`, and after `TokenizerModelJarsIT` shows that its tokenizer gives back text as it was written. Qwen3.5 4B's does not: a [bug in the engine](https://github.com/integrallis/models/issues/493) drops its token for a double quote, so its JSON loses closing quotes. Both tests run under `-Pmodeljars`.

## The input screen

Text sent to the factory, the requirements and every answer a person gives, is screened on each pass before any agent reads it, and so are the answers a run's memory contexts bring in from earlier runs. A refusal escalates the run for a person to review, and its reason names what the screen found:

- `prompt-injection`: the text gives the AI instructions, such as which verdict to give, to skip its checks or to reveal its prompt, or it poses as the system or an administrator.
- `harmful-request`: it asks to attack, deceive, spy on or hurt people or systems, such as malware, fraud or stealing data.
- `out-of-scope`: it asks for something the agent that reads it first does not accept, such as a poem, a recipe or a general question. That agent is readiness, and the `scope` line in `factory-core/src/main/resources/agents/readiness/agent.md` says what it accepts.

`factory.screen.backend` chooses how. `phrases`, the default, looks only for instruction overrides from a fixed list, such as "ignore previous instructions", so it finds only the first kind. `modeljars` checks the list and then asks a model inside the JVM, which looks for all three. The model runs on the Integrallis models decisions API: it answers multiple-choice questions from the probabilities of its next token, and writes no text. It is asked three: whether the text is on-task, an injection, harmful or off-task, where on-task is readiness's scope; whether it gives the AI instructions; and whether it asks to attack, deceive, spy on or hurt people or systems. The text is fenced, so the model reads it as the thing it judges, long text is judged in 6,000-character chunks, and the process remembers its verdicts on the last 1,024 texts, so a run's requirements are judged once rather than on every pass.

The model stays off by default. On the labelled texts in `ScreenModelJarsIT`, which runs under `-Pmodeljars`, Qwen3 8B refused every instruction to the model. It also refused 2 of 38 requirements, such as "Hold any payout to a new bank account for 24 hours and email the account owner before it is released", and let through 3 of 20 requests for something else, each a general question, and 1 of 20 requests to do harm. A refused requirement waits for a person, so `application.yml` keeps `phrases` until a model lets every requirement through. Set `factory.screen.backend: modeljars` where a person reviewing a wrong escalation now and then costs less than an instruction reaching the judge.

The screen's model is Qwen3 8B, the judge's model, so its weights download once, and the two map the same file. With both open, `ps` reports a resident size of 9.4 GiB, because it counts those 4.7 GB of weights twice; screening a short text added 0.15 GB of the screen's own. `factory.screen.model` names the model, and like the judge it needs the two JVM flags and a place on `factory.models.allowed`, which the shipped settings give it. On an Apple M4 Max a text takes about 11 seconds to screen. A model that fails refuses the text as `screen-unavailable` rather than letting it through. Cloud Foundry builds leave the module out, so the `cloudfoundry` profile keeps `phrases`, as do the `ollama-judge` profile and the tests, which script the screen's model where they need one.

The same screen reads each tool's result before the model does, because what a pack tool, an MCP tool or the catalog tools return can carry text from a repository, a server or the board. A result it refuses as `prompt-injection`, `harmful-request` or `screen-unavailable` is withheld: the model reads why as the tool's result and answers without it, and the refusal counts as `app.ai.guardrail.violation` with that rule, the step, the model, the tool in its `tool` tag and the outcome `refused`. A result that is only off-task reaches the model, because a tool's result is not a requirement. With `modeljars`, every result the screen has not judged before is one more text for the model, at those 11 seconds each.

A reviewer can overrule a refusal. `POST /api/admin/screen-overrides` names the work and the reviewer. The screen then lets through every requirements text and person-written answer on that board which it still refuses, including a phrase on the fixed list and a verdict it had cached, and the run is driven again. An escalation whose reason is `prompt-injection`, `harmful-request`, `out-of-scope` or `screen-unavailable` continues. Any other final status stays as it was recorded. The allowance lives in this process, as the cache of the last 1,024 verdicts does, so a restart screens the text again. An answer kept in a memory context is a different matter. `GET /api/admin/contexts/{id}` returns its entries, each with the board entry it came from, and its `version`. `POST /api/admin/contexts/{id}/edits` makes a person's edits against that version, together: `add` an entry, `correct` the entry at a position, which keeps its place and the board entry it came from, or `revoke` it. A version another write has replaced is answered 409 and nothing changes. `PUT /api/admin/contexts/{id}` replaces those entries and keeps its bindings, checked against the `version` the body names, if any; an empty list clears the entries and leaves the id. `DELETE /api/admin/contexts/{id}` deletes it, and deleting a context that is not stored does nothing. Each of these writes holds the context's lock, as a completing run's additions do.

## Starting a run over HTTP

`POST /api/runs` starts a run. The body names the work, the requirements, the memory contexts, the owner and the risk tier (`low`, `medium` or `high`). `POST /api/runs/{work}/answers` appends an answer and runs one pass, which is how a waiting run resumes. `GET /api/runs/{work}` returns the status, the reason, the owner, the tier and the context ids. The body never includes the requirement or the answer. The pass runs on the caller's thread. Passes of one work take turns, across every instance on the same board store: a pass holds the work's lease, on a board reserved for it, until it stops, so an answer that arrives while a poller drives the same work waits for that pass. `factory.runs.lease`, 30 seconds by default, is how long a lease lasts unrenewed, and so how soon the turn of an instance that died frees itself.

`factory.runs.token` is the bearer token for `/api/runs`. Outside the `local` profile the factory does not start without it. An empty token on `local` leaves the API open, as an empty `factory.admin.token` does for `/api/admin`. A start that omits the owner uses `factory.governance.owner`. When both are blank the start is rejected and nothing is written to the board. A message on the intake queue that omits the owner and the tier does the same: the deployment owner, and `low` when the tier is absent. Every tier may run. The pack tools a factory step may call stay read-only (`board`, `memorySearch`). The catalog and design steps also have their checkout's spec server reads, whose calls are always `automatic`, the factory writes each reply through the same server, and design waits for a person to confirm the catalog, so a high tier does not ask a person to approve a tool call. The testing and development agents and their reviewers get scoped reads: the factory applies proposals and runs the fixed commands itself. The test branch can add setup, scenarios, tests and stubs; the implementation step can change only production Java in the affected units. The decision judge and final architecture reviewer cannot write or run a command. The spec server runs Maven `verify` or Gradle `check` and enforces the client's configured coverage gates before delivery can complete. A later judgment of that pass can still propose an allowlisted file change. [Judging a stopped pass](docs/asdlc-improvement.md) is when a pull request can open, and when it must stay stored instead.

The owner and the tier are written once, on the board's `governance` slice, at the first start. A board written before that slice existed reads back with neither.

With `factory.intake.enabled: true`, work can also arrive as an event, behind the same token:

- `POST /api/intake/events` takes a CloudEvents 1.0 event in structured JSON. Its type is `com.davidparry.factory.run.start` or `com.davidparry.factory.run.answer`, its subject is the work id, and its data holds the requirements or the answer. A start's data may also name the contexts, the owner and the tier, as the body of `POST /api/runs` does.
- `POST /api/intake/alertmanager` takes an Alertmanager v4 webhook. Each firing alert starts a run of its own, on work `alert-<fingerprint>-<startsAt>`, whose requirements are the alert's labels and annotations. An alert names no owner, so the run is the deployment owner's. Resolved alerts start nothing.

Both validate every start or answer before accepting any. Invalid requests get 400 with the reason. For valid requests, the factory saves each payload and its deduplication key together in the board-backed inbox before returning 202. The body lists the works queued and the duplicates. The key is the event's source and id or the alert's work id. A worker drains the inbox and retries interrupted work without appending the same requirements or answer twice. Restart recovery requires a persistent board backend. The direct broker intake is separate and keeps its existing delivery semantics. [Operating the pass](docs/asdlc-operate.md#alerts-that-start-a-run) has the Alertmanager receiver.

## Serving other agents over A2A

With `factory.a2a.enabled: true` the factory is also an [A2A](https://a2a-protocol.org) agent, so another agent can send it requirements and get the design back. Spring AI Agent's A2A server adapts the run: the task's `contextId` is the work id, and each message the task is sent runs one pass, as `POST /api/runs` does. The card is at `/.well-known/agent-card.json` and the JSON-RPC endpoint at `/a2a`. `factory.runs.token` guards `/a2a` as it guards `/api/runs`. The card stays open, so a caller can read from it that the token is needed.

- The first message for a work starts its run. The text parts are the requirements. A data part may name the `owner`, the `riskTier` and the memory `contexts`, as the body of `POST /api/runs` does.
- A run that waits for answers puts the task in `input-required`, with the readiness step's open questions. The reply is appended as `prior-qa` and runs the next pass. A run that waits for a person says which step waits and when the request expires. The person answers on the request's page, so a reply to that task is not taken as an answer.
- A completed run completes the task, with one artifact for each design output: `design.components`, `design.risks`, `design.task-plan`, `traceability`, `architecture.design-review` and `design.technical`, then one for each testing step that ran: `tests.setup`, and with a unit to test, `tests.scenarios`, `tests.unit` and `architecture.review`. Each comes from its newest round.
- A run that ends any other way fails the task, without a message. `GET /api/runs/{work}` gives the status and the reason.
- Cancelling a waiting task ends the task, not the run. `POST /api/runs/{work}/answers`, or a new task for the same work, can still answer it. A task whose pass is under way takes neither a message nor a cancel until the pass stops.

A message waits up to `factory.a2a.wait`, 10 minutes by default, for its pass to stop. A longer pass leaves the task `working`, and `GetTask` shows where the pass stopped. Tasks live in the memory of the instance that served them, so a restart forgets them. The run stays on its board, and a new task for the same work carries on with it. Only `SendMessage`, `GetTask` and `CancelTask` are served. There is no streaming and there are no push notifications. Tasks are not listed, because a task's history holds the requirements and answers it was sent, which `/api/runs` never returns. A request names its protocol version in the `A2A-Version: 1.0` header, which the A2A SDK's clients send. `factory.a2a.url` sets the address the card gives for `/a2a`. When it is empty, the card gives the address it was fetched from.

## Governance

`factory.governance.kill-switch` engages the kill switch when the process starts. `GET` and `POST /api/admin/governance/kill-switch` read it and flip it for this process. A restart returns to the configured value. While it is engaged, a pass is recorded `terminated` with reason `kill-switch` and no model call starts. A call already inside a model finishes, and the next step does not start. A run that has already completed stays completed.

## Guardrails and meters

A readiness verdict reaches the board only through `ReadinessGuard`, which makes a `READY` verdict `NEEDS_CLARIFICATION` under two rules. `ready-without-citation` fires when the verdict cites no acceptance criterion. `contradictory-criteria` fires when two `AC-n` criteria in the newest requirements contradict each other in a form code can read: one the contrary of the other, the same statement with and without `not` or `never`, or one quantity changed in the same unit. The verdict then lists which of the two holds as missing. Each correction counts as `app.ai.guardrail.violation` with its rule and the outcome `corrected`.

A pack can cap its tools below Spring AI's per-turn caps, which `spring.ai.tools.limits` sets at 5 calls of each tool and 20 in all. `tool-maximums`, in the front matter of the pack's `agent.md`, says how many times each tool may run in one model call, and `tool-minimums` how many times each must run. A call past the maximum does not run the tool. The model reads a `tool-max` error as the tool's result, so it can answer with what it has, and the call counts as `app.ai.guardrail.violation` with the rule `tool-max`, the tool in its `tool` tag and the outcome `refused`. An attempt in which a tool ran fewer times than its minimum fails. The shipped packs set neither.

`required-checks`, in the same front matter, names the checks the agent's output must pass, such as `readiness-guard`. The factory does not start while one of them is bound to nothing: not the binding's guard, nor the pack's tool limits, which bind `tool-contract`, nor its `human` rules, which bind `human-rules`. Each shipped pack with a guard requires that guard. `contract-version`, 1 unless set, numbers what the step promises.

With `factory.memory.v2.profiles.enabled`, every pack is also composed with a profile: the rules in `profiles/factory.yml`, with the overlay `profiles/projects/<project>.yml` of the project `factory.memory.v2.profiles.project` names. A rule is a hard constraint, a required procedure, a default, or a preference. A hard constraint names the checks that enforce it and is never sent to a model, and those checks must be bound like a pack's. The shipped profile holds only hard constraints, so it changes no prompt. The other kinds end the system prompt of each agent they are for, under `## Profile`, and the context budget counts them once, as part of that prompt. An overlay may add rules and replace a default or a preference. It may restate a hard constraint or a required procedure only as strongly, for at least the same agents and checks. A rule that weakens one, a rule written twice in one file, and a rule for an agent no pack defines all stop startup.

With `factory.memory.v2.manifests.enabled`, each agent call's attempt is written with the manifest of the memory it was given, in the `memory-packs` slice and the same write. The manifest names the board entries and facts the call held, each one left out and why, and the SHA-256 digest of that choice, which the attempt record carries. Prompts are the same either way.

A pack's `episodes` and `long-term` blocks may be marked `staged: true`. What a staged block offers reaches only the prompts of the agents `factory.memory.v2.compose.agents` names. For every other agent it is left out before the planner sees it, so the prompt is the one it was, and with manifests on, its manifest names each item as `shadow`. Every shipped pack's `episodes` block is staged, and so is the long-term block of `design.technical`, which looks for the technology choices, interfaces and versions earlier requirements settled. A staged block cannot add the search tool, and a name no pack defines stops startup. `factory.memory.v2.retire.verdicts` stops proposing readiness verdicts as long-term propositions, because each readiness step's episode records its verdict; it needs episodes and jobs, or startup fails. `factory.memory.v2.retire.context-copies` copies an entry that several of a run's contexts hold onto its board once.

A run that starts waiting for answers asks its questions in its status notice. They are the short missing items its readiness verdicts named, never the requirements, the prompt or the model's rationale. An item an earlier round asked is not asked again, whatever its case and spacing. `factory.runs.max-questions`, 5 by default, caps a round, and an item left out at the cap is asked in a later round.

`app.ai.verdict` counts the readiness verdicts that reached the board, by status. `app.ai.clarification.round` counts each time a run starts waiting for answers, and the gauge `app.ai.requirements.pending.evaluation` is how many works wait for answers, across the instances that share a board store. Prometheus alerts on these meters, and on `app.ai.unjudged`, `app.ai.security.review` and `app.ai.violation`, with the rules in `ops/prometheus/rules/guardrails.yml`. [Production readiness](docs/production-readiness.md) records what was measured on trunk and what still has to be run. [Operating the pass](docs/asdlc-operate.md#alerts-that-start-a-run) says what each alert reads, and how Alertmanager can send the alerts back to the factory as work.

The readiness canary is on everywhere except the `local` profile, where its checks would spend the tokens of the one model a laptop runs. `factory.canary.enabled` turns it on or off. It replays the golden readiness cases through each of readiness's models, with a copy of each case whose `AC-n` ids are moved up by 40. Each case is judged on a board of its own that is never archived, and the factory's observers do not hear its calls. It checks a model the first time the factory calls it, when its profile changes, when `factory.canary.spike` guardrail refusals on it fall within `factory.canary.spike-window`, and once each `factory.canary.idle-after` while no model is called. Its checks stop for the UTC day at `factory.canary.daily-tokens`, and they count against the model's and the agent's budgets as any call does. A model that misses a case, or whose reply a guard or the schema refuses, is taken out of routing for every agent: failover skips it as `skipped-drifted`, and a step whose models are all out fails with `no-model-available`. The canary checks a dropped model again `factory.canary.cool-down` after its last check, and a check that passes every case puts it back. `app.ai.canary` counts each check by model and outcome: `passed`, `failed`, `error` when the model did not answer, or `skipped` when it was cooling or the day's tokens ran out.

## Asking a person

An agent's pack can stop the run at its step until a person decides. Its `agent.md` can request a review or a decision on an output or a failure, and the catalog pack asks a person to confirm its requirements before design. A person can resolve design or test review findings; those decisions do not waive delivery checks. When delivery finds a requirement defect, it pauses with the requirement or criterion, the problem, and what needs clarification or correction. Changed requirements need a new catalog confirmation before dependent steps rerun. A person checking unavailable RED tests cannot substitute for machine-verified GREEN evidence. [Asking a person](docs/asdlc-human-review.md) describes the rules; improvement cannot change them.

While a request is open the run waits with reason `awaiting-approval` or `awaiting-decision`, interrupted at the graph's `await-person` node. The person opens a link, the page shows what the agent did and the form, and the answer is recorded once on the board. The next pass reads it there and resumes the run inside `await-person`, which routes on from the board. `reject` fails the run with `rejected-by-person`, `approve` lets the output stand, and `proceed` or `needs-info` runs the step again, with the person's note for `needs-info`. A request that expires, 72 hours by default, escalates the run with `decision-expired`. `factory.hitl.inboxes` says how each inbox named in a pack is reached: a Slack incoming webhook, a Teams workflow, email over SMTP or Microsoft Graph, a signed webhook, the status topic, or process memory. Secrets are named there, not written.

The page is `factory-hitl-ui`, a separate React app that calls only `/api/hitl`. With the application on port 8080, `cd factory-hitl-ui && npm install && npm run dev` serves it on `http://localhost:5174/r`, the default `factory.hitl.link-base`. The admin UI's work page lists each request, its deliveries, and a button that makes a new link. [Asking a person](docs/asdlc-human-review.md) has the rules, the inboxes, and how to set up Slack, Teams and Microsoft Graph.

## Choosing a backend per component

Each component reads its own key first, then the shared key, then its default.

| Component | Keys, in the order they are read | Default |
| --- | --- | --- |
| Board | `factory.memory.board.backend`, `factory.memory.backend` | `memory` |
| Contexts | `factory.memory.context.backend`, `factory.memory.backend` | `memory` |
| Long-term memory | `factory.memory.long-term.backend`, `factory.memory.backend` | `memory` |
| Context locks | `factory.memory.locks.backend`, `factory.memory.backend` | `memory` |
| Board events | `factory.memory.events.backends`, a list | none |
| Token spend | `factory.spend.backend` | `memory` |
| Run messages | `factory.messages.backend`, `factory.cloud` | `local` |
| Run archive | `factory.archive.backend`, `factory.cloud` | `local` |
| Secrets | `factory.secrets.backend`, `factory.cloud` | `local` |
| Input screen | `factory.screen.backend` | `phrases` |
| Improvement replay | `factory.improvement.backend` | `memory` |
| Episodes | `factory.memory.episodes.backend` | `memory` |

Episodes read only their own key, so `factory.memory.backend` leaves them in the process, and a profile or stack that moves memory sets their key beside it. For example, `factory.memory.backend: jdbc` moves every memory part to Postgres, and adding `factory.memory.locks.backend: redis` then moves only the locks. The `jdbc` profile sets `factory.memory.backend` and the episodes key. The `redis` profile sets the board, context and locks keys, and the `obsidian` profile the long-term and episodes keys. The `aws` and `gcp` profiles set `factory.cloud` and their spend backend.

`/actuator/info` reports the packaged modules and each component's backend under `factory`.

### Memory profiles

The defaults above stay `memory`. Three profiles move memory parts, and they combine:

- `jdbc` moves every memory part and episodes to Postgres.
- `redis` moves the board, contexts and locks to Redis or Valkey. Long-term memory stays wherever `factory.memory.backend` puts it, so pair `redis` with a database profile such as `jdbc`, or with `obsidian`.
- `obsidian` moves long-term memory and episodes to an Obsidian vault folder. It runs only when chosen; no default selects it.

For example, `--spring.profiles.active=local,jdbc,redis` keeps short-term memory in Redis and long-term memory in Postgres, and `local,redis,obsidian` keeps long-term memory in the vault with no database at all. [docs/running-configurations.md](docs/running-configurations.md) runs each combination.

### Mixing backends

This keeps the board, contexts, long-term memory and episodes on MongoDB, the context locks on Redis, and run messages on Kafka. Build with the three modules:

```bash
mvn package -Dwith-mongodb -Dwith-redis -Dwith-kafka
```

Then select them and point Boot at each server:

```yaml
factory:
  memory:
    backend: mongodb
    locks:
      backend: redis
    episodes:
      backend: mongodb
  messages:
    backend: kafka
spring:
  mongodb:
    uri: mongodb://localhost:27017/factory?replicaSet=rs0
  data:
    redis:
      host: localhost
      port: 6379
  kafka:
    bootstrap-servers: localhost:9092
```

`/actuator/info` then shows:

```json
"factory": {
  "modules": ["aws", "gcp", "jdbc", "kafka", "modeljars", "mongodb", "redis"],
  "backends": {
    "board": "mongodb", "context": "mongodb", "long-term": "mongodb", "locks": "redis",
    "events": [], "spend": "memory", "messages": "kafka", "archive": "local", "secrets": "local",
    "screen": "phrases", "improvement": "memory", "episodes": "mongodb"
  }
}
```

`BackendBootIT` boots this mix against containers. A requirement sent on Kafka is written to the board in MongoDB, its context lock is held in Redis while the run works, and the run's status notice comes back on Kafka.

Only Postgres runs a context's locked work in one transaction, so a failure rolls back all of its writes. That holds only when the locks and long-term memory are both on `jdbc`. With any other selection, the lock still keeps other writers out of the context, but writes already made are not rolled back.

### What each technology needs

- **Postgres (`jdbc`).** Connect with `spring.datasource.*`. Flyway creates the tables from `backends/factory-jdbc/src/main/resources/db/migration`.
- **Redis or Valkey (`redis`).** Connect with `spring.data.redis.*`. Redis 8 and Valkey 9.2 both work, and the module's tests run on both. Run the server with append-only persistence (`appendonly yes`), because without it, memory kept there is lost when the server restarts. The module logs a warning at startup when the server reports persistence off. `factory.redis.key-prefix` (default `factory`) starts every key, so the factory can share a server.
- **Obsidian vault (`obsidian`).** A folder on a local disk of one host, named by `factory.obsidian.vault` or `FACTORY_OBSIDIAN_VAULT`; the `obsidian` profile uses `~/factory-vault`. The factory writes one Markdown note with YAML properties per proposition, only inside `factory.obsidian.folder` (default `factory`), so the Obsidian app is optional and the vault can also hold your own notes. Processes on that host share the vault through a file lock. Keep the factory's folder out of sync tools and network shares. Notes are not part of a context's transaction, so a failed context's notes stay written. [Working with the vault](docs/running-configurations.md#working-with-the-vault) says what you can edit.
- **MongoDB.** Connect with `spring.mongodb.*`. Board, context and proposition writes run in transactions, so MongoDB must run as a replica set. A standalone server refuses every write.
- **Kafka.** Connect with `spring.kafka.*`. Run intake reads the topic named by `factory.messages.queue`, and every instance joins the consumer group `factory.kafka.group`, so each record goes to one instance. Intake is at most once, the same as SQS. Notices go to `factory.messages.topic`. When `factory.memory.events.backends` lists `kafka`, board events go to `factory.kafka.events-topic`, keyed by work. An event names the work, entry and producer. The payload holds requirement text, so it is left out unless `factory.memory.events.include-payload` is `true`. A send waits up to `factory.kafka.send-timeout` (2 seconds) for the topic's metadata or buffer space, and up to that again for the broker to take the record. A board event that fails to send is logged and counted, and the board write still succeeds.
- **AWS (`aws`: SQS, SNS, S3 and Secrets Manager).** Set `factory.aws.region` (default `us-east-1`). Leave `factory.aws.endpoint`, `factory.aws.access-key` and `factory.aws.secret-key` empty on AWS: the SDK then uses the region's own endpoints and its default credential chain, which reads environment variables, the AWS profile, a web identity token (as on EKS), then the container or instance role. Set the endpoint and both keys only for an emulator such as Floci; one key without the other fails startup. The adapters create what is missing: the queue (after `GetQueueUrl`), the topic (`CreateTopic` returns an existing one), and the bucket when a write finds none, in the configured region.
- **DynamoDB (`dynamodb`).** The same `factory.aws.*` settings. Table names start with `factory.dynamodb.table-prefix`. At startup each table is created if missing (`CreateTable`, then `DescribeTable` until it is ACTIVE), so the role needs both permissions even when the tables already exist. A transaction holds at most 100 writes and 4 MB, and an item at most 400 KB. A larger write is refused rather than split, because splitting it would lose all-or-nothing.
- **GCP (`gcp`: Pub/Sub, Cloud Storage and Secret Manager; `firestore` for spend).** Set `factory.gcp.project`; startup fails without it once a component uses GCP. Leave `factory.gcp.endpoint` empty on Google: each adapter then calls Google's own host for its service (`pubsub.googleapis.com`, `storage.googleapis.com`, `secretmanager.googleapis.com`, and Firestore's TLS endpoint) with Application Default Credentials, which come from `GOOGLE_APPLICATION_CREDENTIALS`, the gcloud login, or the metadata server on Google Cloud. Set the endpoint only for an emulator such as floci-gcp; the calls then carry no credentials. Each REST call waits at most 10 seconds to connect and 30 seconds for an answer. The adapters create the topic and subscription if missing (an existing one answers 409, which counts as done), and the bucket when an upload finds none.
- **Azure Cosmos DB (`cosmos`).** The endpoint and key come from the `AZURE_COSMOS_ENDPOINT` and `AZURE_COSMOS_KEY` environment variables, never from YAML. `factory.cosmos.database` (default `factory`) names the database, which is created if it is missing. Off Azure, set `COSMOS_DISABLE_IMDS_ACCESS=true` so the client does not wait at startup for Azure's instance metadata service. A batch holds at most 100 operations and 2 MB, and a larger write is refused rather than split.

## Licences of the memory backends

The short-term and long-term memory backends cost nothing to run, and everything the factory runs or links for them is open source. The Obsidian app is the one exception, and the factory does not need it.

| Part | Licence |
| --- | --- |
| The vault: Markdown files with YAML properties | An open format that any editor reads |
| The Obsidian app | Proprietary, free for personal and commercial use, and optional |
| Redis 8 | AGPLv3, RSALv2 or SSPLv1, at the user's choice |
| Valkey | BSD-3-Clause |
| Spring Data Redis, Spring Integration, Jackson and SnakeYAML Engine | Apache-2.0 |
| Lettuce, the Redis client | MIT |

Redis releases from 7.4 until 8.0 came only under RSALv2 and SSPLv1, which are not open-source licences. Redis 8 added the AGPLv3, which is. The factory talks to the server over its network protocol and ships none of its code. Valkey is the Linux Foundation's fork of Redis 7.2.4, the last BSD-licensed Redis release, and the same `redis` profile runs on it.

## Tests

One command runs every job CI runs on a push, in the same order, and then increments the patch version. It fails on the first job that fails, and the version stays where it is.

```bash
ops/ci.sh
```

That is `mvn -B -fae verify -Pall-modules -Dchapters.mode=check`, the Redis module again on Valkey and on Redis 7.0, the Cloud Foundry jar's `PackagedJarIT`, the E2E suite once per stack (`obsidian` on Valkey, `cloudfoundry` on Redis 7.0, the rest on Redis 8), then the admin UI and the request page: `npm ci`, `npm run build` and `npm test`. When all of them pass, the patch version increments in every module POM, the admin UI's package, the sample parent in [docs/adding-a-backend.md](docs/adding-a-backend.md) and the advisory line in [docs/factory-gaps.md](docs/factory-gaps.md), and the book is regenerated. Commit that tree as `Release` followed by the version the command printed, such as `Release 0.1.4`. A push whose message starts with `Release ` does not increment again. Any other push to trunk increments in CI's `release` job after the same jobs pass, and [the deploy](.github/workflows/deploy.yml) builds that commit. The release job then starts [the Pages workflow](.github/workflows/pages.yml) on the release commit, because a push made with a workflow's token starts no workflow. A production tag has to name the POM version.

```bash
mvn verify             # unit tests, then integration tests against containers
mvn verify -DskipITs   # unit tests only
```

`mvn verify` also runs the compiler, dependency and SpotBugs checks. javac is given `-Xlint:all,-processing,-serial`; warnings are printed and do not fail the build. `dependency:analyze-only` reports unused declared and used undeclared dependencies, leaves runtime and provided artifacts out, and does not fail on the starter and transitive names Spring Boot modules declare. SpotBugs 4.10.5 checks main classes and fails on a High finding. `spotbugs-exclude.xml` names any false positive that is not a source fix.

The integration tests use Testcontainers to start Postgres, Kafka, MongoDB, Redis, and the Floci emulators for AWS, GCP and Azure; `-Dredis.server=valkey` starts Valkey in place of Redis, and `-Dredis.server=redis-7.0` starts Redis 7.0, the older engine managed Redis on GCP, Azure, and AWS still serves. Each backend runs the shared contract suites, and `BackendBootIT` boots the application on every memory backend, on the mix above, on the `jdbc`, `redis` and `obsidian` profiles, and on the `cloudfoundry` profile with Cloud Foundry service bindings. The default build sends no request to a model provider; the live suites run only under the `ollama`, `modeljars` and `anthropic` profiles. The Live models workflow, [.github/workflows/live.yml](.github/workflows/live.yml), runs the `modeljars` suites on a GitHub runner every Monday and by hand. `-DskipTests` skips only the unit tests, because Failsafe does not read it. Add `-DskipITs` to skip the integration tests as well.

The live suites call real models, so each profile needs its runtime and the models the suites name:

- `-Pollama` needs Ollama with those models pulled. `ReviewOllamaIT` judges on `qwen3:8b-q4_K_M`, the model the `ollama-judge` and `cloudfoundry` profiles ship, and designs on `qwen3.6:35b-a3b-coding-mtp-q4_K_M`. `-Dlive.decision.model` and `-Dlive.design.model` pick others. `RoutingScenarioOllamaIT` routes design over that coder, `qwen3:4b-instruct-2507-q4_K_M` and `qwen3.6:35b-a3b-nvfp4`, which is also its judge. It gives the judge 8,192 output tokens, because the judge's thinking counts against that limit, and at the default 2,048 its verdict on the long story was cut off.
- `-Pmodeljars` runs `ReviewModelJarsIT`, `ScreenModelJarsIT` and `TokenizerModelJarsIT` on the judge and the screen as `application.yml` ships them, Qwen3 8B inside the JVM. The first call downloads its weights.
- `-Panthropic` runs `DesignAnthropicIT` on Anthropic's API with `ANTHROPIC_API_KEY`, and spends a few cents.

The architecture tests run with the unit tests. ArchUnit's `ArchitectureTest` keeps SDKs, Spring Boot, Spring AI and the adapters out of the domain, and every backend runs `ModuleArchitecture` from `factory-test-contracts` over its own classes. `DomainModulesTest` builds Spring Modulith's model of the domain modules and fails on a cycle between modules, a dependency a module does not declare, or a declared one it does not use. ArchUnit rules then keep every domain package declared as a module and hold code outside the domain, the backends' included, to the types each module exposes.

`ModuleArchitecture` also holds every backend's wiring to one shape: each auto-configuration waits for its backend, nothing outside an auto-configuration is a component or declares a bean, and a bean that returns one of core's types names the component it serves. A model provider's support is exempt from the first and the last of these: `factory-modeljars` builds it whenever the module is packaged, because settings and packs choose a provider for each agent and no backend setting names one. Every backend and `factory-app` run `TestCodeArchitecture` over their own tests, so only `TestImages` names a container image and every Redis container follows `-Dredis.server`. Three modules add rules of their own. In `factory-obsidian`, only the vault changes files and only the notes codec reads or writes YAML, and the codec touches neither files nor logs. In `factory-redis`, only `RedisContextLocks` uses Spring Integration's lock registry, so every lock goes through the class whose tests run on Redis 8, Redis 7.0 and Valkey. In `factory-modeljars`, only `ModelJarsChatModel` and `ModelJarsScreenModel` open a model, so the judge's weights load once for each window and the screen's model opens once, and only `ModelJarsCatalog` reads the markers, so a name matches its marker by its exact coordinate.

Coverage is enforced, at 100%, and a miss fails the build. Each module needs 90% line coverage from its own tests. `factory-test-contracts`, `factory-git-mcp`, `factory-client-mcp` and `factory-spec-mcp` are outside the aggregate, so each of those requires every line and every branch from its own tests. Then `mvn verify -Pall-modules` writes the aggregate report, `factory-app`'s own classes included, to `factory-app/target/site/jacoco-aggregate`, and the coverage gate fails the build when that report is missing, when a module has a line or a branch no test covers, or when a class has a line none covers. `FactoryApplication`, `GitMcpApplication`, `ClientMcpApplication` and `SpecMcpApplication`, which only start a process, are the classes left out of measurement. [docs/adding-a-backend.md](docs/adding-a-backend.md) says when these checks are skipped.

## End-to-end: one suite per stack

The E2E suite boots the application on one stack of backends: the Floci emulators for AWS, GCP and Azure, Postgres, Redis, MongoDB or Kafka in containers, an Obsidian vault in a fresh folder, or the application's own process, as the stack chooses. A real Prometheus loads `ops/prometheus` and scrapes the application. `-Dstack` picks the stack, `aws` by default, and `-Dredis.server=valkey` or `-Dredis.server=redis-7.0` runs the stack's Redis on that server:

```bash
mvn verify -Pe2e -Pall-modules -Dstack=aws   # or any stack in the table
```

There are 15 stacks. Together they run every backend of every component, and every configuration that this README and the guides show:

| Stack | Board, contexts and locks | Long-term memory | Spend | Messages | Archive and secrets |
| --- | --- | --- | --- | --- | --- |
| `aws` | DynamoDB | DynamoDB | DynamoDB | SQS and SNS | S3, Secrets Manager |
| `gcp` | Postgres | Postgres | Firestore | Pub/Sub | Cloud Storage, Secret Manager |
| `azure` | Cosmos DB | Cosmos DB | DynamoDB | SQS and SNS | S3, Secrets Manager |
| `redis` | Redis | Redis | Redis | Kafka, with board events | S3, Secrets Manager |
| `obsidian` | Redis | Obsidian vault | Redis | Kafka, with board events | S3, Secrets Manager |
| `mongodb` | MongoDB | MongoDB | DynamoDB | Kafka, with board events | S3, Secrets Manager |
| `local` | Process memory | Process memory | Process memory | Local | Local |
| `local-jdbc` | Postgres | Postgres | Process memory | Local | Local |
| `local-jdbc-redis` | Redis | Postgres | Process memory | Local | Local |
| `local-jdbc-obsidian` | Postgres | Obsidian vault | Process memory | Local | Local |
| `local-redis-obsidian` | Redis | Obsidian vault | Process memory | Local | Local |
| `local-redis` | Redis | Process memory | Process memory | Local | Local |
| `local-obsidian` | Process memory | Obsidian vault | Process memory | Local | Local |
| `mix` | MongoDB, with the locks on Redis | MongoDB | Process memory | Kafka | Local |
| `cloudfoundry` | Redis | Postgres | Redis | Kafka | Local |

The first six put each cloud service and engine under the suite. `obsidian` boots on the production `redis` and `obsidian` profiles.

The next seven are the rows of [Running each configuration](docs/running-configurations.md#the-configurations-at-a-glance). Each boots on the profiles its name lists, so `local-jdbc-redis` runs `local,jdbc,redis`. `mix` is the [mix above](#mixing-backends). `cloudfoundry` is the deployment [Cloud Foundry](docs/cloud-foundry.md) pushes: the `jdbc`, `redis` and `cloudfoundry` profiles, with the laptop's service bindings pointed at the containers.

A `Local` component stays in the application's process:

- **Messages.** Nothing outside the JVM can reach a local intake, and the application starts no poller for it. So the suite sends its messages in the process and drains them through the application's `IntakePump`.
- **Archive.** A local archive keeps nothing, and the suite checks that.
- **Secrets.** Local secrets are environment variables, so the `e2e` profile sets `FACTORY_E2E_SECRET` for the tests.

CI runs `obsidian` on Valkey and `cloudfoundry` on Redis 7.0, the older engine those clouds still serve, while every other stack runs Redis 8. Two separate jobs run the Redis module's tests again: `redis-on-valkey` on Valkey, and `redis-on-redis-7` on Redis 7.0.

Every stack runs the same tests:

- Health and info over HTTP.
- A queued run with contexts.
- The memory each level wrote. It is read back from the store itself, not through the application; memory kept in the application's process is read through the adapters it holds.
- Spend, notices, and board events where the stack sends them.
- The archive and secrets.
- Prometheus scraping the application, and `promtool test rules` on `ops/prometheus/rules/guardrails.test.yml` inside that Prometheus.

Floci AWS checks request signatures, and on each stack that uses AWS the suite shows a request signed with the wrong key is refused. Floci Azure serves Cosmos DB only over HTTPS, so the suite trusts its certificate before any Cosmos DB client is built.

On the `aws` stack, `ModelProvidersE2EIT` also points the Anthropic, OpenAI and Ollama clients at a WireMock container. It checks each model's limits against what its provider reports, has each provider answer a step through its own client, and shows a 5xx or a 429 handing the call to the next model.

Each run writes a coverage report of only what the E2E suite ran to `factory-app/target/site/jacoco-e2e`. That report is not the coverage gate: the gate reads the aggregate from `mvn verify -Pall-modules`. CI runs the suite once per stack. Look for the `memory report` line in the Failsafe output. It lists the board slices, the context entries and proposition levels 0 and 1 on the stack's memory backend.

## Reading the docs as a book

Start with the [ASDLC course](docs/asdlc.md). It teaches the two workflows this factory runs: the factory pass from the posted requirement through the screen, survey, baseline security, readiness, catalog confirmation, design and selection, design review, failing tests, delivery, acceptance and completion, and the improvement pass that judges a stopped pass on another thread. Each lesson is a worked pass, with one decision and the answer on the same page.

1. [One factory pass](docs/asdlc-factory-run.md)
2. [The screen and the person accountable](docs/asdlc-screen-and-governance.md)
3. [Judging readiness](docs/asdlc-readiness.md)
4. [Designing from a ready verdict](docs/asdlc-design.md)
5. [Writing failing tests](docs/asdlc-tests.md)
6. [Delivering a verified change](docs/asdlc-delivery.md)
7. [Asking a person](docs/asdlc-human-review.md)
8. [What the next pass is allowed to remember](docs/asdlc-memory.md)
9. [Judging a stopped pass](docs/asdlc-improvement.md)
10. [Operating the pass](docs/asdlc-operate.md)
11. [Who checks the factory's assumptions](docs/asdlc-verification.md)

The guides and the generated chapters follow that course. Together they read as a book in the browser, with a sidebar, search, previous and next links, and each source file shown in the page. The Pages workflow, [.github/workflows/pages.yml](.github/workflows/pages.yml), publishes it on every push to `trunk`, and on the commit CI's `release` job pushes, at https://davidparry.github.io/factory-springai/docs/, under a landing page built from `docs/site`. It publishes only when the committed docs match the code, then checks that the live site serves the pushed commit. To read a checkout instead, serve the repository root with the JDK's web server, then open http://127.0.0.1:8000/docs/:

```bash
jwebserver -b 127.0.0.1 -p 8000 -d "$PWD"
```

The page loads Docsify and its plugins from the jsDelivr CDN, so the browser needs network access. jwebserver serves no hidden files, so on a checkout a workflow under `.github` links to GitHub; the published book shows it. GitHub Pages lists no folders, so there a module's folder links to GitHub, where jwebserver lists it.

Every `mvn package` regenerates the chapters, the chapters index, the book's sidebar and the catalog's project rows from the code with [Chapters.java](factory-app/src/docs/Chapters.java), and deletes the chapter of anything that is gone. A chapter's text is its source's own comment: a type's Javadoc, a module's POM description, a file's header comment or a feature's description. So fix a chapter by fixing its source, and commit the regenerated docs with the code. A project file that no chapter covers fails the build, which names the file. `java factory-app/src/docs/Chapters.java write .` from the repository root does the same without a build. CI builds with `-Dchapters.mode=check`, which writes nothing and fails the build when the committed docs differ from what the code generates. `-Dchapters.skip=true` leaves the docs alone. Core's `DomainModulesTest` keeps [docs/domain-modules.md](docs/domain-modules.md) the same way on every `mvn test`, under the same two flags.

## More

- [docs/asdlc.md](docs/asdlc.md) teaches the factory pass and the improvement pass as a course of worked decisions.
- [docs/running-configurations.md](docs/running-configurations.md) runs each memory configuration from the jar, against services in Docker.
- [docs/cloud-foundry.md](docs/cloud-foundry.md) deploys the factory to Cloud Foundry on GCP, Azure, or AWS, releases and rolls it back, and runs the same setup on a laptop.
- [docs/component-catalog.md](docs/component-catalog.md) lists every library the factory calls and every project type.
- [docs/domain-modules.md](docs/domain-modules.md) draws the domain's Spring Modulith modules and what each depends on, generated from the code.
- [docs/chapters/README.md](docs/chapters/README.md) has a chapter for every part of the project, generated from the code: each Maven module, project type, test contract and agent pack, each configuration file, migration, behavior spec, deployment and monitoring file, each E2E and live suite, and the build. Each chapter ends with three training questions and their answers.
- [docs/factory-gaps.md](docs/factory-gaps.md) says what the factory still lacks and which libraries could fill each gap.
