# Running each configuration

This guide starts the factory on each memory configuration, from the built jar, against services in Docker. Every command here was run with the images the tests pin, and the backends each configuration reports are copied from its `/actuator/info`.

The factory keeps four memory parts. The run board, memory contexts and context locks are short-term memory: what runs in progress work with. Long-term memory holds the propositions that completed runs leave behind. By default all four live in process memory and are gone when the process stops. Three profiles move them:

| Profile | What it moves |
| --- | --- |
| `jdbc` | All four parts to Postgres |
| `redis` | The board, contexts and locks to Redis or Valkey |
| `obsidian` | Long-term memory to an Obsidian vault folder |

A part's own key wins over the shared one, so `redis` and `obsidian` override `jdbc` for the parts they move. The README lists the keys under [Choosing a backend per component](../README.md#choosing-a-backend-per-component).

## Before you start

- You need JDK 25, Maven 3.9 and Docker.
- Name every profile you want, starting with `local`. `local` is the default profile only while no profile is named, so `--spring.profiles.active=jdbc` on its own runs without it, and then needs `factory.admin.token` (or a person under `factory.admin.people`) and `factory.runs.token`. `/actuator/metrics` and `/actuator/prometheus` then take the admin token, or `factory.metrics.token` when that is set.
- The application starts without model keys or Ollama, and every configuration below was started that way. Runs need models; see [Giving it work](#giving-it-work).
- The judge runs inside the JVM, so every `java` command below passes `--add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED`. The README's [The judge inside the JVM](../README.md#the-judge-inside-the-jvm) explains why.

## Build once

```bash
mvn -B clean package -Pall-modules -DskipTests
```

`-Pall-modules` packages every backend module. To package only what the memory configurations need, build with `-Dwith-redis -Dwith-obsidian` instead, since `jdbc` and the judge's `modeljars` are packaged by default. `package` stops before the integration tests, and `-DskipTests` skips the unit tests. `clean` leaves a single jar, so the commands below can name it with a wildcard:

```bash
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local
```

The two flags before `-jar` let the judge run inside the JVM. Without them, startup stops and names them. `JDK_JAVA_OPTIONS` can carry them instead, and the `ollama-judge` profile, which puts the judge on Ollama, needs neither. [Giving it work](#giving-it-work) covers the models.

The application listens on port 8080; `--server.port` moves it. `curl -s localhost:8080/actuator/info` shows what it runs on: `factory.modules` lists the packaged modules, and `factory.backends` the backend of each component. `curl -s localhost:8080/actuator/health` lists a `db` component while Postgres is in use and a `redis` component while Redis is. Stop the application with Ctrl+C.

## The configurations at a glance

| Profiles | Board, contexts and locks | Long-term memory and episodes | Services |
| --- | --- | --- | --- |
| `local` | Process memory | Process memory | None |
| `local,jdbc` | Postgres | Postgres | Postgres |
| `local,jdbc,redis` | Redis or Valkey | Postgres | Postgres, and Redis or Valkey |
| `local,jdbc,obsidian` | Postgres | Vault | Postgres |
| `local,redis,obsidian` | Redis or Valkey | Vault | Redis or Valkey |
| `local,redis` | Redis or Valkey | Process memory | Redis or Valkey |
| `local,obsidian` | Process memory | Vault | None |

In all of them, spend stays in process memory, and run messages, the archive and secrets stay `local`, until a cloud profile or their own keys move them. See [Other backends and cloud profiles](#other-backends-and-cloud-profiles).

Each service below runs as a named container that keeps its data in a named volume. The data survives restarting or removing the container, and goes only with the volume.

### `local`: everything in process memory

All four memory parts live in the process. Nothing else needs to run, and everything is gone when the application stops.

```bash
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local
```

`/actuator/info` reports:

```json
"backends": {
  "board": "memory", "context": "memory", "long-term": "memory", "locks": "memory",
  "events": [], "spend": "memory", "messages": "local", "archive": "local", "secrets": "local",
  "screen": "phrases", "improvement": "memory", "episodes": "memory"
}
```

To reset, restart the application.

### `local,jdbc`: everything in Postgres

All four memory parts live in Postgres. Runs in progress and what completed runs learned both survive a restart, and several instances can share them. A context's locked work runs in one transaction, so a failure rolls back all of its writes.

```bash
docker run -d --name factory-postgres -p 5432:5432 \
  -e POSTGRES_DB=factory -e POSTGRES_USER=factory -e POSTGRES_PASSWORD=factory \
  -v factory-postgres:/var/lib/postgresql postgres:18.1
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,jdbc
```

The database, user and password match [application-jdbc.yml](../factory-app/src/main/resources/application-jdbc.yml). `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` point the application at another server. Flyway creates the tables at startup. `/actuator/info` reports:

```json
"backends": {
  "board": "jdbc", "context": "jdbc", "long-term": "jdbc", "locks": "jdbc",
  "events": [], "spend": "memory", "messages": "local", "archive": "local", "secrets": "local",
  "screen": "phrases", "improvement": "jdbc", "episodes": "jdbc"
}
```

The data lives in the `factory-postgres` volume. To reset it, remove the container and the volume: `docker rm -f factory-postgres && docker volume rm factory-postgres`. Flyway creates the tables again on the next start.

### `local,jdbc,redis`: short-term memory in Redis or Valkey, long-term memory in Postgres

The board, contexts and locks move to Redis or Valkey, where every instance shares them. Long-term memory stays in Postgres. A context's locked work is no longer one transaction: the lock still keeps other writers out, but writes already made are not rolled back when the work fails.

```bash
docker run -d --name factory-postgres -p 5432:5432 \
  -e POSTGRES_DB=factory -e POSTGRES_USER=factory -e POSTGRES_PASSWORD=factory \
  -v factory-postgres:/var/lib/postgresql postgres:18.1
docker run -d --name factory-redis -p 6379:6379 -v factory-redis:/data redis:8.6.0-alpine --appendonly yes
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,jdbc,redis
```

For Valkey, start it in Redis's place as [Redis or Valkey](#redis-or-valkey) shows; the profile stays the same. `/actuator/info` reports:

```json
"backends": {
  "board": "redis", "context": "redis", "long-term": "jdbc", "locks": "redis",
  "events": [], "spend": "memory", "messages": "local", "archive": "local", "secrets": "local",
  "screen": "phrases", "improvement": "jdbc", "episodes": "jdbc"
}
```

Redis keeps its data in the `factory-redis` volume as long as it runs with `--appendonly yes`. To reset it, run `docker rm -f factory-redis && docker volume rm factory-redis`, and reset Postgres as in the previous section.

### `local,jdbc,obsidian`: long-term memory in the vault, the rest in Postgres

What completed runs learn is written as Markdown notes in an Obsidian vault folder, while the board, contexts and locks stay in Postgres. The vault is a folder on this host, `~/factory-vault` unless `FACTORY_OBSIDIAN_VAULT` names another. Notes written during a context's locked work are not rolled back when the work fails.

```bash
docker run -d --name factory-postgres -p 5432:5432 \
  -e POSTGRES_DB=factory -e POSTGRES_USER=factory -e POSTGRES_PASSWORD=factory \
  -v factory-postgres:/var/lib/postgresql postgres:18.1
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,jdbc,obsidian
```

At startup the log names the folder the notes go to, for example `Long-term memory is kept in the Obsidian vault folder /Users/you/factory-vault/factory: 0 notes in 0 contexts`. `/actuator/info` reports:

```json
"backends": {
  "board": "jdbc", "context": "jdbc", "long-term": "obsidian", "locks": "jdbc",
  "events": [], "spend": "memory", "messages": "local", "archive": "local", "secrets": "local",
  "screen": "phrases", "improvement": "jdbc", "episodes": "obsidian"
}
```

Episodes, when they are recorded, are notes in the same folder, one per episode under `_episodes`, in a folder per agent. To reset long-term memory and episodes, delete the factory's folder inside the vault: `rm -rf ~/factory-vault/factory`. Only that folder belongs to the factory, so never delete a vault that also holds your own notes. Reset Postgres as above.

### `local,redis,obsidian`: short-term memory in Redis or Valkey, long-term memory in the vault

This is the pairing the two profiles are made for: the board, contexts and locks in Redis or Valkey, and long-term memory as notes in the vault. No database is needed.

```bash
docker run -d --name factory-redis -p 6379:6379 -v factory-redis:/data redis:8.6.0-alpine --appendonly yes
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,redis,obsidian
```

`/actuator/info` reports:

```json
"backends": {
  "board": "redis", "context": "redis", "long-term": "obsidian", "locks": "redis",
  "events": [], "spend": "memory", "messages": "local", "archive": "local", "secrets": "local",
  "screen": "phrases", "improvement": "memory", "episodes": "obsidian"
}
```

Adding `jdbc`, as in `local,jdbc,redis,obsidian`, leaves the memory parts where they are and moves the improvement replay to Postgres, so Postgres has to be running. `/actuator/info` then reports `"improvement": "jdbc"`. The vault lives on one host, so run every instance of this configuration on that host. Reset Redis and the vault as in the sections above.

### `local,redis` or `local,obsidian` on its own

Each profile also works on its own, with a caveat:

- `local,redis` keeps long-term memory in process memory. What completed runs learned is lost when the application stops, while their boards survive in Redis. Pair `redis` with `jdbc` or `obsidian` instead.
- `local,obsidian` keeps the board, contexts and locks in process memory. A run in progress is lost when the application stops, and only one instance can run, while what completed runs learned survives in the vault.

```bash
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,redis      # with Redis running
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,obsidian
```

They report, in that order:

```json
"backends": {
  "board": "redis", "context": "redis", "long-term": "memory", "locks": "redis",
  "events": [], "spend": "memory", "messages": "local", "archive": "local", "secrets": "local",
  "screen": "phrases", "improvement": "memory", "episodes": "memory"
}
"backends": {
  "board": "memory", "context": "memory", "long-term": "obsidian", "locks": "memory",
  "events": [], "spend": "memory", "messages": "local", "archive": "local", "secrets": "local",
  "screen": "phrases", "improvement": "memory", "episodes": "obsidian"
}
```

## Redis or Valkey

One `redis` profile serves both servers. Valkey is the Linux Foundation's BSD-licensed fork of Redis; the README's [Licences of the memory backends](../README.md#licences-of-the-memory-backends) compares the two. The factory sends the same commands with the same settings to either, and CI runs the Redis module's tests on both. To run Valkey, start it in Redis's place, on the same port and under the same container name:

```bash
docker run -d --name factory-redis -p 6379:6379 -v factory-valkey:/data valkey/valkey:9.2.0-alpine --appendonly yes
```

Each server keeps its own volume here, `factory-redis` or `factory-valkey`, so switching starts with empty short-term memory. To reset Valkey, run `docker rm -f factory-redis && docker volume rm factory-valkey`.

- **Connection.** Boot connects with `spring.data.redis.*`, which the profile sets to `localhost:6379`. `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PORT` and `SPRING_DATA_REDIS_PASSWORD` override it. `factory.redis.key-prefix` (default `factory`) starts every key, so the factory can share a server.
- **Persistence.** Run the server with `--appendonly yes`. Without it, the board, contexts and locks are lost when the server restarts. The application asks the server at startup and logs this warning when append-only persistence is off: `Redis reports append-only persistence off, so board, context and long-term memory kept there are lost when it restarts. Set appendonly yes, or use a Redis service that keeps its data.` On a managed service that keeps its data another way, the warning needs no action.
- **Locks.** Context locks use Spring Integration's `RedisLockRegistry`. Redis 8 and Valkey 9.2 both answer its conditional `SET` and `DELEX`. On an older server it logs `CAS/CAD for value operations not supported, falling back to Lua script` and uses Lua scripts instead, which lock the same way.

## Working with the vault

**Where it is.** `factory.obsidian.vault` names the vault; the `obsidian` profile sets it to `~/factory-vault`, and `FACTORY_OBSIDIAN_VAULT` moves it. The factory writes only inside `factory.obsidian.folder` (default `factory`), which must lie inside the vault, so the vault can also hold your own notes.

**Opening it in Obsidian.** The Obsidian app is optional; the factory writes the files itself. To browse what the factory has learned, choose "Open folder as vault" in Obsidian and pick the vault folder. Each note's properties appear in its Properties panel, its subject is an alias, and the tags `factory/<type>` and `factory/<status>` group the notes.

**The layout.** There is one note per proposition, named by its GUID, in a folder per context:

```text
~/factory-vault/
  factory/
    .factory/
      lock                    held while a note is written
      accessed/               when each proposition was last read, one file per context folder
    product-billing-9801beb0/
      3f1c2a0e-4b5d-4e6f-8a7b-9c0d1e2f3a4b.md
```

A context id made only of lowercase letters, digits, `-` and `_` names its folder as it is. Any other id, such as `product:billing`, becomes a readable name followed by a short hash, as in `product-billing-9801beb0`. A note looks like this:

```markdown
---
factory-id: "3f1c2a0e-4b5d-4e6f-8a7b-9c0d1e2f3a4b"
factory-context: "product:billing"
factory-subject: "readiness:REQ-1"
factory-type: "episodic"
factory-status: "active"
factory-confidence: 0.91
factory-importance: 0.5
factory-decay: 0.05
factory-level: 0
factory-pinned: false
factory-reinforced: 0
factory-producer: "agent:readiness"
factory-created: "2026-11-26T00:27:07.930896Z"
factory-revised: "2026-11-26T00:27:07.930896Z"
factory-sources:
- "REQ-1#8"
aliases:
- "readiness:REQ-1"
tags:
- "factory/episodic"
- "factory/active"
---
Requirements REQ-1 were judged READY with confidence 0.91.
```

**What you can edit.** The factory reads a note again whenever its file changes. You can edit the text under the properties, and `factory-confidence`, `factory-importance`, `factory-pinned` and `factory-status` (`active`, `superseded`, `contradicted` or `stale`). Leave three things alone:

- `factory-id` is the note's identity.
- `factory-context` must keep naming the folder's context; a note that names another context drops out of its folder's queries.
- `.factory/` holds the lock and the access times.

The factory rewrites a note only when it updates that proposition, for example when it marks it stale. `aliases`, `tags` and any property you added are rewritten from the factory's properties then. Deleting a note makes the factory forget that proposition, and its id is never used again.

**A note it cannot read** is skipped with a warning that names the file and the reason, such as `Skipped the note 3f1c2a0e-4b5d-4e6f-8a7b-9c0d1e2f3a4b.md in the vault folder 'product-billing-9801beb0': factory-confidence is not a number`. The rest of the vault keeps working, and the note is read again once it is fixed.

**One host.** Keep the vault on a local disk of the host the factory runs on. Processes on that host take turns through a file lock, so several instances there are safe. Two hosts writing one vault, a network share, or a sync tool such as Obsidian Sync, iCloud Drive or Dropbox can produce conflicting copies and lost writes. Keep the factory's folder out of them, or let other devices only read it. When two notes in a folder carry the same `factory-id`, the factory keeps the one named `<id>.md` and warns about the other.

## Giving it work

The `local` messages backend is in-process, so nothing outside the JVM can send it work. Work from outside arrives through a messages backend: `aws` (SQS), `gcp` (Pub/Sub) or `kafka`. This example adds Kafka to `local,redis,obsidian`. It needs the Kafka module, which `-Pall-modules` or `-Dwith-kafka` packages.

```bash
docker run -d --name factory-kafka -p 9092:9092 apache/kafka:4.2.0
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,redis,obsidian \
  --factory.messages.backend=kafka --spring.kafka.bootstrap-servers=localhost:9092
```

`/actuator/info` now reports `"messages": "kafka"`. Intake reads the topic `factory-runs`, named by `factory.messages.queue`. Send a requirement as one JSON record:

```bash
echo '{"work":{"value":"REQ-1"},"kind":"START","owner":"Ada Lovelace","text":"Invoices are issued in EUR and kept for 90 days.","contexts":["product:billing"]}' \
  | docker exec -i factory-kafka \
      /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic factory-runs
```

The producer is one of Kafka's command-line tools, which come with the broker's image, so it runs in the broker's container. The record has five fields:

- `work.value` is the work's id. Later messages for the same work use it again.
- `kind` is `START` for requirements, or `ANSWER` for an answer to a clarification question.
- `owner` is the person accountable for the work. A start must name one, unless `factory.governance.owner` names one for the whole deployment.
- `text` is the requirements or the answer. The [input screen](../README.md#the-input-screen) checks it before any model reads it.
- `contexts` names the memory contexts the run reads, and writes to when it completes.

The requirement lands on the board at once. On Redis, count the work's entries:

```bash
docker exec factory-redis redis-cli HLEN 'factory:board:{REQ-1}:entries'
```

On Postgres, list them:

```bash
docker exec factory-postgres psql -U factory -d factory \
  -c "SELECT sequence, slice FROM memory_entry WHERE work_id = 'REQ-1' ORDER BY sequence"
```

The run then calls models. A run that waits for answers, completes or escalates sends a notice on `factory-run-status`, named by `factory.messages.topic`:

```bash
docker exec factory-kafka \
  /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic factory-run-status --from-beginning
```

A run that fails, for example because a model is missing, sends no notice; the board's `run-status` slice holds `FAILED` and the reason. Text the screen refuses escalates the run before any model reads it, with the reason `prompt-injection`, or with `harmful-request` or `out-of-scope` too when its model is on. A run that completes leaves its propositions in long-term memory, which with `obsidian` means new notes in the context's folder. To reset Kafka, run `docker rm -f factory-kafka`.

Another agent can send the same work over A2A instead, with no messages backend. Start the jar with `--factory.a2a.enabled=true` as well, read the card, and send the requirement as a message whose `contextId` is the work's id:

```bash
curl -s localhost:8080/.well-known/agent-card.json
curl -s localhost:8080/a2a -H 'Content-Type: application/json' -H 'A2A-Version: 1.0' -d '{"jsonrpc":"2.0","id":1,
  "method":"SendMessage","params":{"message":{"messageId":"m-1","contextId":"REQ-2","role":"ROLE_USER","parts":[
  {"text":"Invoices are issued in EUR and kept for 90 days."},{"data":{"owner":"Ada Lovelace","contexts":["product:billing"]}}]}}}'
```

The response holds the task. Its `status.state` is `TASK_STATE_INPUT_REQUIRED` when readiness has questions, and the status message lists them. Answer with another message that sends the task's `id` as `taskId`. A completed task holds the design outputs as its `artifacts`. The README's [Serving other agents over A2A](../README.md#serving-other-agents-over-a2a) covers the rest.

**Models.** With the default settings, design runs on Claude, which needs `ANTHROPIC_API_KEY`, and falls back to Ollama's `qwen3.6:35b-a3b-coding-mtp-q4_K_M`. Reviewers use OpenAI `gpt-6.1-sol` on the Responses API when `OPENAI_API_KEY` is set. Pull that model with `ollama pull`, and set `OLLAMA_BASE_URL` if Ollama is not on `localhost:11434`. The judge runs inside the JVM on Qwen3 8B, which is why every command here passes two flags to java. It runs on the CPU only, so it is slower than Ollama on a Mac's GPU: a review takes 30 to 50 seconds on an Apple M4 Max. The first run also downloads 5 GB of weights into `~/.modeljars/cache`, which adds a few minutes to it. With `--factory.screen.backend=modeljars`, the input screen also asks that model about the requirements and each answer before the judge reads them, which takes about 11 seconds a text; the README's [The input screen](../README.md#the-input-screen) says why it is off by default. To run the judge on Ollama's `qwen3:8b-q4_K_M` instead, Ollama's build of the same model, pull it and add the `ollama-judge` profile, as in `--spring.profiles.active=local,redis,obsidian,ollama-judge`. On the same Mac's GPU, a review takes 5 to 8 seconds. A jar built with `-Dwithout-modeljars` needs that profile. If Ollama has not pulled the judge, the first readiness step fails with the reason `not-found`. `/actuator/health` shows each model's limits check.

## Running verified delivery

Use a checkout with a supported Maven or Gradle Java build, a JDK and the project wrapper or build tool available on the factory host. `factory.tests.run.enabled` and `factory.tests.run.timeout` control execution. The test branch records the RED baseline; `build.check` then runs Maven `verify` or Gradle `check` against the affected builds and requires fresh reports showing that previously RED tests ran and passed. Configure coverage in the client build; the runner honors that project's gates. The factory repository's own aggregate coverage gate does not set the threshold for client builds.

The production author, the build, the code security checkpoint, the read-only decision judge, and the final architecture reviewer are separate stages, in that order. The default `decision` role runs inside the JVM through ModelJars. With `ollama-judge`, `development.validate` requests a 40,960-token context for the observed diff and reviewed tests; readiness keeps its ordinary window. Cloud Foundry pins that judge window at 32,768. The [admin Agents page](asdlc-operate.md#where-each-decision-shows-up) shows the prompt, model role and tools for each agent; `build.check` uses a fixed command, not a prompt. `factory.runs.max-review-rounds` bounds rework. `cloudfoundry` still disables client build execution: an unavailable build leaves delivery unverified, not completed.

## Asking a person

The shipped catalog pack stops a run for a person once its step has written requirements into a checkout's spec catalog: design waits until someone confirms them. To make another step ask, add a `human` block to its pack under `factory-core/src/main/resources/agents/`, as [Asking a person](asdlc-human-review.md) shows, and build again. Then give the factory an inbox. A `memory` inbox keeps its notices in the process and sends nothing:

```bash
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,redis,obsidian \
  --factory.messages.backend=kafka --spring.kafka.bootstrap-servers=localhost:9092 \
  --factory.hitl.inboxes.local.type=memory --factory.hitl.default-inboxes=local
```

A request's link opens `http://localhost:5174/r`, the default `factory.hitl.link-base`. Serve the page there, and it forwards its two calls to the factory on port 8080:

```bash
cd factory-hitl-ui && npm ci && npm run dev
```

With a `memory` inbox, take the link from the admin UI: "New link" on the work page shows a new one. To receive the link as mail, run Mailpit, and name an `email` inbox instead. An `email` inbox sends notices outside the process, so the factory does not start without an admin token, even on `local`. Give yourself one under `factory.admin.people`, and paste it into the admin UI's token box, so what you decide there records `person:you`:

```bash
docker run -d --name factory-mailpit -p 1025:1025 -p 8025:8025 axllent/mailpit:v1.34.1
export FACTORY_ADMIN_PEOPLE_YOU=$(openssl rand -hex 32) && echo "$FACTORY_ADMIN_PEOPLE_YOU"
java --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED \
  -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,redis,obsidian \
  --factory.messages.backend=kafka --spring.kafka.bootstrap-servers=localhost:9092 \
  --spring.mail.host=localhost --spring.mail.port=1025 \
  --factory.hitl.inboxes.mail.type=email --factory.hitl.inboxes.mail.from=factory@localhost \
  --factory.hitl.inboxes.mail.to=you@localhost --factory.hitl.default-inboxes=mail
```

The standalone message arrives on http://localhost:8025, with an "Open request" button. `ops/local/run.sh` starts the page behind nginx on port 5174 and uses its own Mailpit on ports 11025 (SMTP) and 18025 (inbox) by default. It sets `spring.mail` and prints the inbox URL. See [On the laptop](cloud-foundry.md#on-the-laptop) for the launcher port overrides. A run waiting for a person reports `waiting` with the reason `awaiting-approval` or `awaiting-decision`, and its notice on `factory-run-status` names the request. To reset the standalone Mailpit container above, run `docker rm -f factory-mailpit`.

## Other backends and cloud profiles

The memory profiles combine with the cloud profiles and the other backends:

- The `aws` profile sets `factory.cloud: aws`, which puts run messages on SQS and SNS, the archive on S3 and secrets in Secrets Manager, and it keeps spend in DynamoDB. `factory.memory.backend: dynamodb` moves memory to DynamoDB too.
- The `gcp` profile sets `factory.cloud: gcp`, for Pub/Sub, Cloud Storage and Secret Manager, and keeps spend in Firestore. It needs `factory.gcp.project`.
- `factory.memory.backend: mongodb` or `cosmos` keeps every memory part in MongoDB or Azure Cosmos DB.
- `factory.messages.backend: kafka` and `factory.memory.events.backends: [kafka]` send run messages and board events through Kafka.

The README's [What each technology needs](../README.md#what-each-technology-needs) lists their settings, and [Mixing backends](../README.md#mixing-backends) shows a mix. The E2E stacks are runnable references: [E2EStack](../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) names each stack's profiles. Six stacks, `aws`, `azure`, `redis`, `obsidian`, `mongodb` and `mix`, add an `application-e2e-<stack>.yml` from [the integration resources](../factory-app/src/integration/resources) that selects only backends; the rest boot on production profiles alone.

## Tests for each configuration

`mvn verify -Pall-modules` runs the unit and integration tests of every module. Among them, `BackendBootIT` boots the production `jdbc,redis`, `jdbc,redis,obsidian` and `jdbc,redis,cloudfoundry` profiles against containers, and checks that `factory.memory.backend: obsidian` is refused. [Cloud Foundry](cloud-foundry.md) covers the last.

The Redis module on Valkey, and on Redis 7.0, the older engine managed Redis on GCP, Azure, and AWS still serves:

```bash
mvn install -DskipTests -DskipITs -pl backends/factory-redis -am
mvn verify -pl backends/factory-redis -Dredis.server=valkey
mvn verify -pl backends/factory-redis -Dredis.server=redis-7.0
```

The E2E suite runs every configuration in this guide. Each row of [the table above](#the-configurations-at-a-glance) is a stack named after its profiles, from `local` to `local-obsidian`, and boots on those profiles alone. Postgres and Redis run in containers, and the vault is a fresh folder. For example, run `local`, `local-jdbc-redis`, and `local-redis-obsidian` on Valkey:

```bash
mvn verify -Pe2e -Pall-modules -Dstack=local
mvn verify -Pe2e -Pall-modules -Dstack=local-jdbc-redis
mvn verify -Pe2e -Pall-modules -Dstack=local-redis-obsidian -Dredis.server=valkey
```

The Kafka example under [Giving it work](#giving-it-work) has no stack of its own, but its parts are covered. The `obsidian` stack keeps memory as `local,redis,obsidian` does, with run messages on Kafka, and the `mix` stack runs Kafka messages with spend, the archive and secrets kept local. The README's [End-to-end](../README.md#end-to-end-one-suite-per-stack) section lists all 15 stacks, among them the README's mix and the Cloud Foundry deployment.

`-Dredis.server=valkey` and `-Dredis.server=redis-7.0` work with every command that starts a Redis container. An architecture rule, `TestCodeArchitecture`, refuses a test that starts Redis from its own image instead of `TestImages.redisServer()`, so no Redis test misses the switch.

## Troubleshooting

**A backend whose module is not packaged.** Startup stops before any bean is built and names each setting. With the default modules and `local,redis,obsidian`, it says:

```text
Description:

factory.memory.board.backend is 'redis' but no packaged module provides it (packaged: aws, gcp, jdbc, modeljars).
factory.memory.context.backend is 'redis' but no packaged module provides it (packaged: aws, gcp, jdbc, modeljars).
factory.memory.long-term.backend is 'obsidian' but no packaged module provides it (packaged: aws, gcp, jdbc, modeljars).
factory.memory.locks.backend is 'redis' but no packaged module provides it (packaged: aws, gcp, jdbc, modeljars).

Action:

Build factory-app with -Dwith-redis, or set factory.memory.board.backend to memory, dynamodb or jdbc.
Build factory-app with -Dwith-redis, or set factory.memory.context.backend to memory, dynamodb or jdbc.
Build factory-app with -Dwith-obsidian, or set factory.memory.long-term.backend to memory, dynamodb or jdbc.
Build factory-app with -Dwith-redis, or set factory.memory.locks.backend to memory, dynamodb or jdbc.
```

Build with `-Dwith-redis -Dwith-obsidian` or `-Pall-modules`.

**The JVM started without the judge's flags.** Startup fails, and the last cause in the stack trace says:

```text
factory.models.decision.model is 'org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3', which modeljars runs inside this JVM, but the JVM started without --add-modules=jdk.incubator.vector and --enable-native-access=ALL-UNNAMED; start java with --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED, or set JDK_JAVA_OPTIONS to them
```

Start java with both flags, as the commands here do, or add the `ollama-judge` profile to put the judge on Ollama.

**A jar built with `-Dwithout-modeljars`.** Without the `ollama-judge` profile, startup fails with `Provider MODELJARS has no ProviderSupport bean; supported providers are [OPENAI, ANTHROPIC, OLLAMA]. Build factory-app with -Dwith-modeljars`. Add the profile, or build with the module.

**No vault.** Selecting `obsidian` for long-term memory without the `obsidian` profile leaves `factory.obsidian.vault` unset. Startup then fails, and the last cause in the stack trace says `factory.obsidian.vault names no folder; set it to the vault that holds long-term memory, for example with FACTORY_OBSIDIAN_VAULT`. Set it, or add the profile.

**`factory.memory.backend: obsidian`.** The vault keeps only long-term memory and episodes, so naming it for every part is refused:

```text
factory.memory.backend is 'obsidian' but obsidian provides no board, context or locks; it provides long-term and episodes.
```

Set `factory.memory.long-term.backend: obsidian` instead, which is what the `obsidian` profile does.

**A vault folder it cannot write.** Startup goes on and logs `The Obsidian vault folder ... is not writable, so long-term memory cannot be saved`. Saving a proposition fails until the folder's permissions are fixed.

**Redis persistence off.** See the warning under [Redis or Valkey](#redis-or-valkey).

**Port 8080 in use.** Add `--server.port=8081`, and use that port with `curl`.
