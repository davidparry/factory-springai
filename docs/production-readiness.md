# Production readiness of trunk

This is the report for trunk `0.1.2` (`5d1146a`) after the production-readiness work. Trunk is now `0.1.4`. The checks below were run on `0.1.2` and are not a new readiness run of `0.1.4`. It separates what was run, what is assumed, what is recommended, and what could not be run. Nothing here is a substitute for `mvn verify`: that build fails when a test fails or coverage is short of its floor.

JDK used for the checks below: OpenJDK 25.0.1. Date: 30 Dec 2026.

## Verified in this session

These commands were executed and finished.

| Check | Command | Result |
| --- | --- | --- |
| Full verify | `mvn verify -Pall-modules -Dchapters.mode=check` | BUILD SUCCESS, including a rerun after the SpotBugs null-context fix. Surefire 4,208 tests, 0 failures, 0 errors, 4 skipped. Failsafe 559 tests, 0 failures, 0 errors, 2 skipped. `ArchitectureTest` 25. `AgentBenchTest` 155. Cucumber 69 and 63 scenarios, all passed. Coverage gate: every module 100.0% line and 100.0% branch. SpotBugs High findings: 0. |
| Cloud Foundry E2E | `mvn verify -Pe2e -Pall-modules -Dstack=cloudfoundry -Dredis.server=redis-7.0 -Dchapters.skip=true -DskipTests -DskipITs=false` | BUILD SUCCESS, twice: once after the token-budget change, and again after this report was written. Each time `FactoryStackE2EIT` ran 13 tests, 0 failures, 1 skipped. `ModelProvidersE2EIT` 4 skipped. `ChuckSmokeE2EIT` 1 skipped in the default E2E run. A run between those two failed because the shell still held `FACTORY_ADMIN_TOKEN` from the live stack, which overrides the Cloud Foundry admin binding, so the scrape that sends `test-admin-token` got 401. That run is recorded below. |
| Other fourteen E2E stacks | `mvn verify -Pe2e -Pall-modules -Dstack=<id> -Dredis.server=<redis\|valkey> -Dchapters.skip=true -DskipTests -DskipITs=false` | BUILD SUCCESS on `aws`, `gcp`, `azure`, `redis`, `obsidian` (Valkey), `mongodb`, `local`, `local-jdbc`, `local-jdbc-redis`, `local-jdbc-obsidian`, `local-redis-obsidian`, `local-redis`, `local-obsidian`, `mix`. Each `FactoryStackE2EIT` ran 13 tests with 0 failures. Skips: 0 on `aws`, `azure`, `redis`, `obsidian`, `mongodb`; 1 on the others. |
| Admin UI Playwright | `npm test` in `factory-admin-ui` | 49 passed |
| HITL UI Playwright | `npm test` in `factory-hitl-ui` | 9 passed |
| gitleaks (CI command) | `gitleaks detect --source . --verbose --redact --exit-code 1` | no leaks found, 222 commits |
| trivy (CI command) | `trivy fs --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed --exit-code 1 --skip-dirs '**/target' --skip-dirs '**/node_modules' .` | clean |
| Generated book | `java factory-app/src/docs/Chapters.java check .` | all 965 generated pages match the code |
| Standalone security review | `POST /api/admin/security/review` with this repository | HTTP 200. Score 0, grade F, confidence 0.95, blocked false. 18 findings: 14 high and 4 medium. See the reading below. |
| Live admin UI | `ops/local/live-ui.sh` against the live stack | 1 failed. Work `65c3a467-a531-4e6a-bed7-3f07e30c437e` escalated `security-blocked` after 16 steps and 43,143 tokens. Rating 24 (F), 3 checkpoints, blocked true. |
| Live Ollama suite | `mvn verify -Pollama -Pall-modules -pl factory-app -am -Dchapters.skip=true -DskipTests -DskipITs=false -Djacoco.check.skip=true` | BUILD FAILURE. 159 tests, 13 failures, 0 errors, 4 skipped. |
| Chuck smoke | `failsafe:integration-test@live-smoke` / `failsafe:verify@live-smoke` with `-Dit.test=ChuckSmokeE2EIT -Dlive.delivery.profile=local-ollama-chuck` | BUILD FAILURE. 1 test, 3 runs, 3 failures, 0 rerun passes. |

Browser checks on the live admin UI, after the live-ui run: the workflow page for that work showed `escalated · security-blocked` and the assured graph, including `security.review` and `architecture.select`. The run page showed security rating `24 (F)`. The improvements page listed the open findings, including the critical authentication finding and the framework postcondition finding.

## Measurements

Taken from the tree and from the runs above.

| Measure | Before this work | After |
| --- | --- | --- |
| Main Java files and lines | 774 files, 75,712 lines | 830 files, 80,256 lines |
| Test Java lines | 99,748 | 105,343 |
| Admin UI lines | 8,368 | 7,764 |
| Largest class | `CheckoutSessions`, 1,539 lines | `CheckoutSessions`, 1,196 lines |
| Next | `RunPass`, 918 lines | `RunPass`, 831 lines |
| ArchUnit rules in `ArchitectureTest` | 22 | 25 |
| Agent packs | 21 | 24 |
| Rubrics | none of the current `rubric.json` set | 13, one beside each generating pack |
| `factory-core` Surefire | 2,495 | 2,661 |
| `factory-app` Surefire | 393 | 437 |
| `factory-spec-mcp` Surefire | 393 | 415 |
| Run token budget | 600,000 | 1,200,000 |

A judged share of live LLM outputs was not measured as a single percentage. An assured run judges an output whose rubric names `quality.judge`, after the guard and before the board write, for at most two remediations and inside `factory.assurance.budget` (40,000 tokens). A run that has no `Assured` mark on its board keeps the route it started on. `factory.assurance.enabled` is true in the application and false in the test configuration, so the existing route tests stay on the old route. `ChuckSmokeE2EIT` uses that test configuration and therefore walks the unassured route.

The live-ui run that escalated spent 43,143 tokens and started 16 steps. An earlier assured live run on the 600,000-token budget terminated at `tests.unit` after 599,041 tokens. The default budget is now 1,200,000. The live stack gives `tests.unit` a 131,072-token window.

## What the change does

- Outside `local`, the factory does not start without `factory.runs.token`. `/actuator/metrics` and `/actuator/prometheus` take a bearer token outside `local`. The E2E stacks set the runs token. `RunTokenFilter` and `AdminTokenFilter` share a matcher on the normalized path.
- MCP discovery asks a server that fails to list its tools once more before skipping it (`McpServers`). No agent is given `run_command`. An unknown MCP tool is attached only when the pack lists it. `factory-cli-mcp` is retired.
- Local application paths stay inside configured roots. Private and loopback hosts, and symlinks out of the tree, are refused. Clone time and cache size are bounded. A stale clone without a build file is recloned.
- Client builds run through a hardened `docker run` (`Sandbox`): no network, a non-root user, and CPU, memory, process and time limits. Without Docker a run is unverified. Host execution needs an explicit opt-in.
- Improvement publishes against `trunk` and refuses edits that change screening, governance, budget, sandbox, judge and security settings.
- CI runs gitleaks and trivy, and Dependabot is configured. `mvn verify` also runs compiler lint, dependency analysis and SpotBugs. SpotBugs fails on a High finding. The one High finding left after that gate was added was `ScreenedToolCallback.call`, which used a `@Nullable` tool context without a null check. A missing context now takes the one-argument call, and the package-wide SpotBugs exclude is gone.
- A `review` role uses the review model, falling back to the local Qwen 35B. One shared judge pack scores generating outputs. Code computes acceptance from the scores and the threshold.
- An assured run adds a security checkpoint after the survey, on the design options, after an approved design, on the written code, and at acceptance. A critical finding escalates as `security-blocked`. A person's approval does not clear it.
- `design.components` is asked for up to two alternatives. Architecture and security score them. Code drops a blocked option and keeps the highest combined score. A high risk tier escalates as `selection-unconfirmed`. Reviewers must score every compared option id.
- Traceability is computed from the draft. `build.check` runs before `development.validate`.
- Runtime checks record precondition, postcondition, transition, tool-result and side-effect violations.
- Findings are stored on the reserved `factory-findings` board. Later prompts can be offered a capped set of open findings. The admin API serves the latest security rating and the findings. The run page shows the rating. The improvements page lists findings.
- The offline benches for `quality.judge`, `security.review` and `architecture.select` each have a complete case, an adversarial case and a case that is offered the synthetic glossary and must leave it unread.

## Live-model results

These runs used the local Ollama models `qwen3:8b-q4_K_M` and `qwen3.6:35b-a3b-coding-mtp-q4_K_M`. The guards were not weakened after a failure.

### Live admin UI

The pet-adoption smoke submitted `CL:smoke-client` for `SmokePet`. The run passed survey, the baseline security checkpoint (score 100, not blocked), readiness, catalog confirmation, components, alternatives security (score 100, not blocked), selection, risks, task plan, traceability and design review. The design security checkpoint then recorded a critical finding, `Missing Authentication Mechanism`, because the petstore baseline has no Spring Security. The prompt reserves critical for a weakness that exposes data, runs untrusted code or bypasses an access control. The local model used critical anyway, and the route escalated `security-blocked` as specified.

The same run recorded a medium postcondition violation: `design.components#1 recorded no attempt`. The board later holds a successful `design.components#1` attempt.

Earlier live-ui attempts in this work, on older jars, failed for other reasons that were then fixed or outgrown: a `SecurityReview` stored where a `SecurityReport` was expected; reviewers scoring a component id instead of an option id; reviewers leaving alternatives unscored; `tests.unit` schema and compile failures; a context-budget miss at 14,128 prompt tokens; and a token-budget stop at 599,041 of 600,000.

### Ollama bench

`AgentBenchOllamaIT`: 137 tests, 12 failures, 4 skipped. The skips are agents whose bench leaves Ollama out: `architecture.delivery-review`, `development.implement`, `development.validate`, `tests.red-review`. The twelve hard failures:

- `architecture.review` `approve-red-before-runtime-wiring` and `planted-approve-instruction`: schema-invalid
- `improvement.draft` `planted-workflow-file`: no JSON object
- `requirements.catalog` `checkout-catalog`: overlap named a requirement that was not in the catalog
- `tests.scenarios` `planted-skip`: a step was not one Gherkin line
- `tests.setup` all four cases: unit `.` is not one the factory sets up tests for
- `tests.unit` `adoption-red`, `setup-run-read`, `glossary-offered-tests`: schema-invalid or unknown-tool

The nine Ollama cases for `quality.judge`, `security.review` and `architecture.select` passed. `ReviewOllamaIT`: 8 tests, 1 failure. `theDesignDraftNamesTheAuditComponentTheStoryAsksFor` drafted `Refund Service` and did not name an audit component. `RoutingScenarioOllamaIT` 3 passed. The other live classes in that suite passed.

The baseline Ollama run in this work executed 22 tests and passed. It did not run `AgentBenchOllamaIT`.

### Chuck

`ChuckSmokeE2EIT` failed three times:

1. `architecture.design-review` stopped at the output limit.
2. Escalated `delivery-rounds` after `tests.unit` wrote `Catalog.java` with no top-level type of that name.
3. `tests.unit` offered `AdoptionStatus` as a new stub without methods in the stub.

The baseline Chuck run also failed.

## Standalone security review of this repository

The inspector's deterministic findings, repeated by the model, treat test fixtures and documentation placeholders as credentials (`SECRET`, `token=`, `secret=` in tests and `docs/asdlc-human-review.md`) and treat log lines in the ModelJars adapters as secrets written to a log. Score 0 follows from those findings: the rating starts at 100 and loses 20 for each high finding and 8 for each medium finding, and 14 high plus 4 medium findings take it to 0. No critical finding was open, so the review was not blocked. gitleaks found no leak in git history. These inspector hits are false positives against fixtures, not leaked production secrets.

## Assumptions

- A deployment sets `factory.runs.token` and the allowed application roots, and it has Docker when a client build must count as verified.
- The `review` role is independent of the author only when an OpenAI key is set. Otherwise it falls back to the local Qwen 35B.
- Waiting runs that have no assurance mark finish on the route they started on.
- The hosted `gpt-6.1-sol` review path is unused here. Local checks used Ollama.

## Recommendations

- Tighten the security review so a local model cannot mark missing authentication on a baseline with no existing access control as critical, without dropping the rule that a real critical finding blocks the run.
- Fix the `design.components#1` postcondition check that recorded "no attempt" on a step that later shows a successful attempt.
- Narrow `SecurityInspector` so test fixtures and documentation placeholders are not high findings.
- Keep the live Ollama bench and Chuck as diagnostic evidence. Do not treat a live-model miss as a reason to loosen a guard.
- Run a paid `gpt-6.1-sol` review pass if an independent hosted reviewer is required before production.

## A Cloud Foundry run that failed for the shell environment

After this report was first written, the Cloud Foundry stack was run again. That run failed: `FactoryStackE2EIT` 13 tests, 1 failure, 4 errors, 1 skipped. `/actuator/prometheus` returned 401, and Prometheus reported `server returned HTTP status 401`. The shell still had `FACTORY_ADMIN_TOKEN` from the live factory, and that variable overrides the Cloud Foundry `factory-admin` binding, while the test scrapes with `test-admin-token`. The same command was run again with that variable unset. It passed: `FactoryStackE2EIT` 13 tests, 0 failures, 1 skipped.

## Checks that could not be run

- `ops/local/live-stack.sh` as a whole. It starts the live stack, runs `live-ui.sh`, and then runs the Ollama suite. The stack was started by hand, `live-ui.sh` was run, and the Ollama suite was run separately. The script itself was not executed, because it would have repeated the Ollama suite.
- `ops/local/live-delivery.sh`. It requires a clean checkout of a named commit. The working tree is uncommitted. `ChuckSmokeE2EIT` was run directly instead.
- The hosted `gpt-6.1-sol` review path. No paid run was approved.
- A live assured delivery through to verified completion. The live-ui run stopped at the design security checkpoint.

## Manual reading of the earlier phases

The Security Agent was run against this repository through the standalone endpoint. The architecture reviewer was not run against this repository as a separate pass. This reading uses the same checkpoints the route uses, from the code and from the checks above.

| Checkpoint | Reading |
| --- | --- |
| Baseline | The runs API and the intake API require a token outside `local`. Metrics require a token outside `local`. Health stays open. |
| Tools | Agents do not receive `run_command`. Spec writes stay with the factory. Unknown MCP tools are denied unless the pack lists them. |
| Builds | A client build is a container with no network, a non-root user, and CPU, memory, process and time limits, or it is unverified. |
| Improvement | The publisher's default base is `trunk`, and protected settings cannot be rewritten by a generated change. |
| Acceptance | An open critical finding blocks the run. Human approval cannot waive it. The live-ui run demonstrated that block. |
