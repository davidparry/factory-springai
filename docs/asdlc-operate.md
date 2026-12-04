# Operating the pass

The lessons before this one decide a status, a refusal, a verdict, a design step, a memory, or a judgment. This lesson is where you look to see that decision, and which settings change it. The admin UI is [factory-admin-ui/src/App.tsx](../factory-admin-ui/src/App.tsx). It has no generated chapter: the generator covers Java, packs, and project files, and this client is TypeScript. The API it calls is [AdminController](chapters/admin/AdminController.md), [RunController](chapters/admin/RunController.md), and [PrometheusController](chapters/admin/PrometheusController.md).

Leave the token box empty while the `local` profile is active. Outside that profile, set `factory.admin.token` and type the same value. `factory.runs.token` is the separate bearer token for `POST /api/runs`.

## Where each decision shows up

| You want to know | Open |
| --- | --- |
| How many passes sit in each state, which backend each component uses, and which `app.ai.*` meters this process is publishing | Overview |
| The work id, the factory status, and the improvement state of a pass | Runs, then the run |
| The suggestion, the kind, the publish note, the local ref, the diff, and the conversation the worker read | Improvements, or the judgments on the run |
| Board events for a work | Events |
| Samples and alerts from a Prometheus server | Prometheus |
| The chapter for a type, from inside the UI | A chapter link |

A suggestion can be deleted once the improvement row is no longer open. The Prometheus page reads the server named by `factory.prometheus.url`. It does not scrape this process. The `local` profile points that URL at `http://127.0.0.1:9090`, which is the Prometheus in the Cloud Foundry laptop stack. An empty URL leaves the page with nothing to chart. Overview still lists the meters this process publishes, including `app.ai.run.status`, `app.ai.screen`, `app.ai.step.attempt`, and `app.ai.guardrail.violation`. `app.ai.verdict` and `app.ai.clarification.round` are reserved names. They do not appear because nothing registers them.

## Settings that change a lesson

These are the switches the earlier lessons depend on. The shipped values are in [application.yml](../factory-app/src/main/resources/application.yml).

- `factory.screen.backend` is `phrases`. The screen lesson's malware text reaches `readiness` until this is `modeljars`.
- `factory.improvement.git.enabled` is false. An accepted, allowlisted judgment still gets a local `improve/` ref, and the publish note says the remote pull request was not opened. `true` asks GitHub, and only when `factory-github-token` resolves. The publisher still never merges.
- `factory.improvement.enabled` is true. `false` leaves the daemon thread off, and pending rows wait.
- The `jdbc` profile sets `factory.improvement.backend` to `jdbc`, so the replay survives a restart. Without it the replay is in the process, including when Redis or the vault holds the board.
- `factory.governance.kill-switch` and `POST /api/admin/governance/kill-switch` stop the next factory step in this process. They do not delete a judgment already stored.
- `factory.runs.max-clarification-rounds` is 3. The third readiness verdict that still needs a citation or an answer escalates.
- `factory.runs.engine` is `coordinator`. `graph` drives the same pass on a Spring AI Agent graph, which keeps a checkpoint on the board after each node it completes, so a pass after a restart starts after the last completed node. The board, the notices and the meters read the same either way, and a run one engine left waiting goes on under the other.

[Running each configuration](running-configurations.md) is the command that selects the memory profile. [Cloud Foundry](cloud-foundry.md) is the same factory with the judge and the screen model left out of the build, so the screen stays on `phrases` there.

## Exercise

You want three outcomes at once. The malware requirements from the screen lesson must be refused before `readiness` reads them. The judgment of that pass must still be on the Improvements page after a restart. An accepted allowlisted code change must become a pull request.

Decide the settings, and decide what those settings still must not do.

### Answer

Set `factory.screen.backend` to `modeljars`. Run with the `jdbc` profile so the replay is in Postgres. Set `factory.improvement.git.enabled` to true and provide a secret that resolves `factory-github-token`. The pull request can open. It must not merge. A path outside the allowlist must still be stored as `instruction` with `review rejected the draft`, and the publisher must not be called for it. The factory run's tools stay read-only, so the risk tier still adds no approval step around `board` or `memorySearch`.
