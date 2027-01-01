# Operating the pass

The lessons before this one decide a status, a refusal, a verdict, a design step, a memory, or a judgment. This lesson is where you look to see that decision, and which settings change it. The admin UI is [factory-admin-ui](../factory-admin-ui/src). [App.tsx](../factory-admin-ui/src/App.tsx) maps each address to a screen in [pages](../factory-admin-ui/src/pages), the pieces several screens share are in [parts](../factory-admin-ui/src/parts), the sidebar and top bar are in [shell](../factory-admin-ui/src/shell), and the cards, tables, and badges are in [ui](../factory-admin-ui/src/ui). It has no generated chapter: the generator covers Java, packs, and project files, and this client is TypeScript. The API it calls is [AdminController](chapters/admin/AdminController.md), [RunController](chapters/admin/RunController.md), and [PrometheusController](chapters/admin/PrometheusController.md).

Leave the token box empty while the `local` profile is active. Outside that profile, set `factory.admin.token` and type the same value. `factory.runs.token` is the separate bearer token for `POST /api/runs`, for `/a2a` when the A2A server is on, and for `/api/intake` when the intake is on. Outside `local` the factory does not start without it. `/actuator/metrics` and `/actuator/prometheus` take the admin token, or `factory.metrics.token` when that is set; `/actuator/health` and `/actuator/info` stay open.

## Where each decision shows up

The sidebar groups the screens: Monitor holds Overview, Events, and Prometheus; Pipeline holds Requirements, Workflow, Runs, and Run ids; Agents and tools holds Agents and MCP servers; Learning holds Improvements. A screen with sections shows them as tabs, and the open tab is part of the address, such as `/runs/<id>?tab=judgments`, so a link or the Back button returns to the same section.

| You want to know | Open |
| --- | --- |
| How many passes sit in each state, which backend each component uses, and which `app.ai.*` meters this process is publishing | Overview |
| The work id, the factory status, and the improvement state of a pass | Runs, then the run's Summary tab |
| The board, contexts, and long-term propositions a pass read | The run's Memory tab, or the work or context it names |
| The suggestion, the kind, the publish note, the local ref, the diff, and the conversation the worker read | Improvements, then a suggestion's Suggestion, Change, and Evidence tabs, or the run's Judgments and Conversation tabs |
| Where a requirement is on the workflow, each step's attempts and review rounds, and what waits for a person | Workflow, then a session's Run, Requests for a person, and Memory tabs |
| Which passes share a work, context, or proposition id | Run ids |
| The model role, guard, skills, tools, board slices, and system prompt of an agent | Agents, then the agent |
| The MCP servers this process is connected to, and the tools each one offers | MCP servers |
| Board events for a work | Events |
| Samples and alerts from a Prometheus server | Prometheus, with a tab for each metric group |
| The chapter for a type, from inside the UI | The Explain button beside a heading, or a name with a dotted underline, then the chapter link in the explanation |

A suggestion can be deleted once the improvement row is no longer open. The Prometheus page reads the server named by `factory.prometheus.url`. It does not scrape this process. The laptop launcher sets that URL to its own Prometheus at `http://127.0.0.1:19090` by default. An empty URL leaves the page with nothing to chart. Overview still lists the meters this process publishes, including `app.ai.run.status`, `app.ai.screen`, `app.ai.step.attempt`, `app.ai.guardrail.violation`, and the gauge `app.ai.requirements.pending.evaluation`, which is there from startup. `app.ai.verdict` appears once a readiness verdict reaches the board, and `app.ai.clarification.round` once a run first waits for answers.

The **JVM** tab includes garbage collection, memory, classes, and application startup and readiness timing. **Threads** shows JVM and Tomcat thread counts alongside executor pool sizes, queues, and tasks. **Process** shows process and system resource usage and disk metrics. **Factory**, **HTTP**, **Data & Messaging** (JDBC, connection pools, Redis client, and Kafka), **Logging**, and **Prometheus** (including scrape health and self-monitoring) each have their own tab. **Other** holds unrecognized metrics. **All** still shows every metric from the store; tab counts reflect the current text filter and count metric names, not separate label series.

## The pass in order

On Workflow, follow one work from the posted requirements to `completed`. An assured run shows this chain: the requirements text, the screen, `architecture.survey`, `security.review` at baseline, `readiness`, `requirements.catalog`, catalog confirmation, `design.components`, `security.review` at alternatives, `architecture.select`, risks, the task plan, traceability, `architecture.design-review`, `security.review` at design, `design.technical`, `tests.setup`, and with a unit to test `tests.scenarios`, `tests.unit` and `architecture.review`. Delivery then shows `development.implement`, `build.check`, `security.review` at the code checkpoint, `development.validate` and `architecture.delivery-review`. An assured run then records the acceptance checkpoint. A verified delivery marks this run's requirements implemented when the run completes. The checkout holds the finished project. A critical proposal waits as `security-proposal` when auto-approve is off. An unfixed critical finding escalates `security-blocked`. A requirement finding appears as a pause for a person: read the specific feedback and confirm any changed catalog wording before expecting downstream steps to rerun.

For delivery, open the run's `development.implement`, `build.check`, `security.review` at the code checkpoint, `development.validate`, and `architecture.delivery-review` attempts. Read the actual changed paths and diff, the build and test outcomes, the code security report, the judge's citations, and the final design findings together. Check that they describe the same candidate. An assured run then records the acceptance checkpoint. See [Delivering a verified change](asdlc-delivery.md).

## Settings that change a lesson

These are the switches the earlier lessons depend on. The shipped values are in [application.yml](../factory-app/src/main/resources/application.yml).

- `factory.assurance.enabled` is true. The route then inserts the security checkpoints and `architecture.select`. `factory.assurance.security-review.auto-approve` is true, and the `security.review` pack also sets `auto-approve: true`. A critical proposal is accepted without a person only when both are true. `factory.assurance.enabled: false` keeps the route a run had before those checkpoints.
- `factory.screen.backend` is `phrases`. The screen lesson's malware text reaches `readiness` until this is `modeljars`.
- `factory.improvement.git.enabled` is false. An accepted, allowlisted judgment still gets a local `improve/` ref, and the publish note says the remote pull request was not opened. `true` asks GitHub, and only when `factory-github-token` resolves. The publisher still never merges. The default base branch is `trunk`.
- `factory.applications.roots` is empty, which lets a run name a directory under the process temp directory. A non-empty list confines local paths to those roots. The sandbox is always allowed. A public clone is refused unless the host resolves only to public addresses, and it stops after `factory.applications.clone-timeout` (60s). The cache keeps `factory.applications.cache-size` trees (32).
- `factory.improvement.enabled` is true. `false` leaves the daemon thread off, and pending rows wait.
- The `jdbc` profile sets `factory.improvement.backend` to `jdbc`, so the replay survives a restart. Without it the replay is in the process, including when Redis or the vault holds the board.
- `factory.governance.kill-switch` and `POST /api/admin/governance/kill-switch` stop the next factory step in this process. They do not delete a judgment already stored.
- `factory.runs.max-clarification-rounds` is 3. The third readiness verdict that still needs a citation or an answer escalates.
- `factory.runs.max-questions` is 5. A waiting run's status notice asks at most that many of its verdict's missing items in one round, and asks the rest in a later one.
- `factory.runs.max-design-review-rounds` is 2. The design review reads at most two rounds of components and task plans, so it sends them back at most once, and its review of the last round, when it still asks for changes, waits for a person.
- `factory.runs.max-review-rounds` bounds review and delivery rework. `factory.runs.max-steps`, the run deadline, and the token budget still apply. Exhausting rounds cannot complete delivery on an outstanding finding.
- `factory.runs.lease` is 30 seconds. A pass holds its work's turn while it runs, renewing it every third of that, so a second pass of the work waits for the first on every instance that shares the board store. The turn of an instance that dies in a pass frees itself once its lease runs out.
- `factory.intake.enabled` is false. `true` serves `POST /api/intake/events` and `POST /api/intake/alertmanager`, the two endpoints the next section's receiver sends to.
- `factory.spec.jar` is `classpath:spec/factory-spec-mcp.jar`, the spec MCP server the factory's own jar carries, and `SPEC_MCP_JAR` names another build of it. The factory starts one server per checkout, on the java it runs on, the first time a step asks for that checkout's spec tools. It stops the server once it has been idle for `factory.spec.idle`, 10 minutes, and starts it again on the next call. A jar that is not there, or a server that does not start within two minutes, leaves a run with checkouts waiting before the catalog step, with the refusal as its clarification question. The name and version of the server that wrote a run's catalog are recorded on its board as `spec-release`, such as `factory-spec-mcp 0.1.4`.
- `factory.tests.run.enabled` and `factory.tests.run.timeout` govern the checkout runner. The spec server uses the checkout's wrapper or the build tool on `PATH`. Delivery uses Maven `verify` or Gradle `check`, preserving the client's configured coverage checks. Deployed Cloud Foundry defaults to off; `ops/local/run.sh` defaults to on unless `FACTORY_TESTS_RUN_ENABLED=false`. A disabled or missing runner leaves verification unavailable, even if a person reviewed the RED artifacts. A client's build executes its own code on this host.
- `factory.canary.enabled` is true on every profile except `local`, so the live models replay the golden cases. A model that misses one is taken out of routing for every agent until a later check passes it, and a step whose models are all out fails with `no-model-available`. On `local` no live model replays them.
- `factory.admin.token` is empty on `local`, which leaves the admin API open, screen overrides included, until an inbox sends notices outside the process: then the factory does not start without a token. `factory.admin.people.<name>` gives each person a token of their own, so an answer or a screen override they make records `person:<name>`. The shared token records `person:admin`. While the API is open, an answer records `person:local` and an override records the name its request gives, which nothing checks.
- `factory.runs.token` is empty on `local`, which leaves `/api/runs`, `/api/intake` and `/a2a` open. Outside `local` the factory does not start without it.
- `factory.metrics.token` is optional. Outside `local`, `/actuator/metrics` and `/actuator/prometheus` require a bearer token: this one, or an admin token. Health and info stay open.

## Alerts that start a run

[ops/prometheus/rules/guardrails.yml](../ops/prometheus/rules/guardrails.yml) holds nine alert rules on the factory's meters. Eight are warnings. `SecurityReviewBlocked` is critical. `prometheus.yml` loads them, and `guardrails.test.yml` beside them is promtool's test of them.

| Alert | Reads | Fires on |
| --- | --- | --- |
| `GuardrailViolationsFiring` | `app_ai_guardrail_violation_total`, by rule and step | any violation in the last 5 minutes, held for 1 minute |
| `ToolLimitHitRepeatedly` | that counter's `tool-max` series, by step and tool | more than 0.1 refusals a second over 15 minutes, held for 5 minutes |
| `McpCallsUnverified` | `app_ai_mcp_call_total`'s `unverified` series, by step and tool | any refused call in the last 5 minutes, held for 1 minute |
| `McpCallsFailing` | `app_ai_mcp_call_total`, by step and tool | more than a fifth of the calls that reached the server failing over 15 minutes, held for 5 minutes |
| `SchemaRetriesExhausted` | `app_ai_schema_retry_total` | more than 0.1 repair rounds a second over 15 minutes, held for 5 minutes |
| `RequirementsBacklogStuck` | the gauge `app_ai_requirements_pending_evaluation` | a value above 0, held for 30 minutes |
| `JudgeUnavailable` | `app_ai_unjudged_total` with outcome `judge-unavailable`, by step | any such outcome in the last 5 minutes, held for 1 minute |
| `SecurityReviewBlocked` | `app_ai_security_review_total` with outcome `blocked`, by checkpoint | a critical finding in the last 5 minutes, held for 1 minute |
| `RuntimeViolationHigh` | `app_ai_violation_total` with outcome `high`, by step | more than 0.1 a second over 15 minutes, held for 5 minutes |

A `tool-max` series counts the calls a pack's `tool-maximums` refused, so `ToolLimitHitRepeatedly` stays quiet until a pack sets one, and the shipped packs set none. The gauge counts the works whose runs wait for answers, from an index the instances that share a board store share.

Alertmanager can send these alerts back to the factory as work. With `factory.intake.enabled` on, a webhook receiver pointed at `/api/intake/alertmanager` starts a run for each firing alert, owned by `factory.governance.owner`, whose requirements are the alert's labels and annotations. The endpoint sits behind `factory.runs.token`, which Alertmanager sends as a bearer token from `http_config.authorization`:

```yaml
route:
  receiver: factory
receivers:
  - name: factory
    webhook_configs:
      - url: https://factory.example.com/api/intake/alertmanager
        send_resolved: false
        http_config:
          authorization:
            type: Bearer
            credentials_file: /etc/alertmanager/factory-runs-token
```

The file holds the token, so it stays out of the configuration; `credentials` takes it inline instead. A resolved alert starts nothing, so `send_resolved: false` only saves the requests. Alertmanager's repeats and retries of one firing share a work id, `alert-<fingerprint>-<startsAt>`, so they start one run between them, and the same alert firing again later starts another.

[Running each configuration](running-configurations.md) is the command that selects the memory profile. [Cloud Foundry](cloud-foundry.md) is the same factory with the judge and the screen model left out of the build, so the screen stays on `phrases` there.

## Exercise

You want three outcomes at once. The malware requirements from the screen lesson must be refused before `readiness` reads them. The judgment of that pass must still be on the Improvements page after a restart. An accepted allowlisted code change must become a pull request.

Decide the settings, and decide what those settings still must not do.

### Answer

Set `factory.screen.backend` to `modeljars`. Run with the `jdbc` profile so the replay is in Postgres. Set `factory.improvement.git.enabled` to true and provide a secret that resolves `factory-github-token`. The pull request can open. It must not merge. A path outside the allowlist must still be stored as `instruction` with `review rejected the draft`, and the publisher must not be called for it. The risk tier still adds no approval step around the factory run's own tools, though they write the checkout's catalog, and none of these settings makes a person review the requirements before design uses them.
