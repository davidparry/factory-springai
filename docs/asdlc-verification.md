# Who checks the factory's assumptions

A run on `CL:chuck-smoke` has `completed`. The checkout holds a requirements catalog: the business requirements say `acceptance.by: user`, the technical ones `automatic`, and `design/technical-design.md` is written. Before anyone builds on that output, you need three answers for each assumption the factory made: what checked it, who controls that check, and what happens when the assumption is wrong. This lesson takes those answers from the code and from runs of this factory, not from the other lessons, and it says which were seen in a run. Eight live runs found the gaps described under [What eight live runs showed](#what-eight-live-runs-showed-before-the-changes), and the factory changed because of them. The table and the sections describe the factory after those changes. Since then the spec server has been factory-spec-mcp, a Java port in this repository of the Rust spec tool those runs used, and [Replacing the spec tool](#replacing-the-spec-tool) says what that took away.

## The verdict

The factory now keeps the writing and the approval of its requirements away from the models. Every requirement reaches the catalog through the checkout's spec server, which records `by: automatic` for the factory's writes and for every agent's. Design starts only after a person confirms what the catalog step wrote, and only that confirmation sends `by: user`. The board records who confirmed: the person an admin token names, or the inbox a link was sent to.

Each step's answer still goes through a Java guard before it is written to the board ([PackAgent](chapters/adapter/agent/PackAgent.md)), and the model cannot talk its way past one. The guards check form and coverage as well as consistency: each criterion has to be one Given/When/Then scenario, said once, and every criterion has to be cited by a component. None of them checks that a requirement says what the request meant. The only checks of the catalog as a whole are the spec server's validation and the person who confirms it.

The guards, the golden cases, the bench expectations, the prompts, the improvement allowlist and now the spec server all live in this repository. A CODEOWNERS file names their owner, and the improvement loop may not edit them. The owner's review binds only once branch protection on trunk requires it, and that is a GitHub setting this repository does not hold. No checker's rules live outside the repository any more: the Rust spec tool was the last, and factory-spec-mcp, which replaced it, ships inside the factory's own jar. The name and version of the server that wrote a run's catalog are recorded on the run's board.

A wrong assumption now stops a run when it breaks consistency, a criterion's form, the coverage of the criteria, or the spec server's validation, or when the person who confirms the catalog sees it. A behavior that never reaches the catalog, or a requirement that misreads the request, still passes every check except a reader, as the run after the changes showed.

## What the pass produces

The route is fixed ([FactoryRoute](chapters/adapter/graph/FactoryRoute.md)): the architecture survey, readiness, the catalog, a person's confirmation, then components, risks, the task plan, traceability and the technical design. Its output is text: a requirements catalog in the checkout and five design outputs. No step writes code, runs tests, or reviews an implementation. The step and token limits in [application.yml](chapters/files/configuration/application-yml.md) were sized for implement, test and fix steps this route does not have.

## Each assumption and its check

**Observed** means a run of this factory showed it. **Implemented** means the code does it, and no run here showed it.

| Assumption | What checks it | Who controls the check | When it is wrong |
| --- | --- | --- | --- |
| The requirements are ready to design from. | [ReadinessGuard](chapters/domain/readiness/ReadinessGuard.md) | This repository | A READY verdict with no citation is downgraded (observed, scripted model). A citation that does not support READY passes (implemented). |
| Every behavior in the request becomes a requirement. | The person who confirms the catalog before design | That person | Nothing else compares the request with the requirements, so a confirmed catalog that leaves a behavior out goes on to design (implemented). |
| The requirements say what the request meant. | The person who confirms the catalog | That person | "Regardless of capitalization" became "replaced with the name in lowercase", the confirmation accepted it, and the technical design carried it on (observed). |
| A person approved the requirements. | [HumanGate](chapters/domain/run/HumanGate.md)'s confirm request, then the spec server's `requirement_decide` | The person who answers, and the catalog pack's `confirm` rule | Design waits until each ask the run wrote is confirmed and ready. Without a `confirm` rule the run escalates as `unconfirmed-catalog`. Only the confirmation sends `by: user` (observed). |
| Requirements are written through the spec server. | [CheckoutSessions](chapters/adapter/agent/CheckoutSessions.md) writes each reply through the server's `requirement_create`, as `automatic` | This repository: factory-spec-mcp | A write the server refuses takes back what the attempt wrote, and the step fails as `spec-refused` (implemented). The Rust spec tool it replaced logged every write of a live run (observed). factory-spec-mcp keeps no log, so the catalog is the record. |
| The catalog the factory leaves is one the spec server accepts. | `validate_spec` after the catalog and technical-design steps | This repository: factory-spec-mcp | An invalid catalog takes back the attempt and fails the step (implemented). The catalog passed the Rust tool's `spec validate` (observed). ChuckSmoke now asks `validate_spec` of a factory-spec-mcp process of its own, the same code that wrote the catalog. |
| Each criterion is one Given/When/Then scenario, said once. | [CatalogGuard](chapters/domain/readiness/CatalogGuard.md), on the catalog agent's reply | This repository | A criterion without given, when and then, one said twice, or an id given to two criteria is refused, and the step tries again (implemented). The spec server's wording findings are still only findings. |
| The component draft covers the requirements. | [DesignGuard](chapters/domain/design/DesignGuard.md), through [RequirementIds](chapters/domain/memory/RequirementIds.md) | This repository | A criterion no component cites fails the draft. A requirement is covered through its criteria (implemented). |
| Later design outputs trace to the requirements. | The risk, task-plan, traceability and technical-design guards | This repository | An answer that disagrees with the draft fails its step (implemented). |
| The text is safe for an agent to read. | [PromptScreen](chapters/domain/run/PromptScreen.md), phrases by default | This repository, and an override's reviewer | A refusal escalates the run. An override records its reviewer on the board: the person a token names or, while the API is open, the name the request gives, which nothing checks (implemented). |
| The readiness model still judges as it did. | [ReadinessCanary](chapters/adapter/agent/ReadinessCanary.md), on every profile but `local`, and the weekly live review suites | This repository | A model that misses a golden case is out of routing for every agent until a later check passes it, and a step with no model left fails as `no-model-available` (implemented). A release tag deploys only while the latest weekly live run passed (implemented). The verdict on the same request still varies from run to run (observed). |
| The agent packs handle what a model may reply. | `GoldenSetTest` and the offline bench, on scripted replies | This repository | A hard check fails the build (observed). A failed fact check is only reported. Neither tests a live model. |
| A stopped pass should change a file. | Triage, one draft, one review and an allowlist | The same `decision` model role as the agents it judges | The allowlist refuses the guards and the other code that checks the factory's work, but still admits `application*.yml`, which holds switches such as the canary's. A change is stored or committed to a local branch, and nothing merges it (implemented). |
| A person decided before the run went on. | [HumanGate](chapters/domain/run/HumanGate.md) | The person an admin token names, or whoever holds an inbox's link | A decision records `person:<name>` from a token, or `inbox:<name>`: the inbox a link went to, not who read it (implemented). `person:chuck` was recorded (observed). |
| An agent works only inside its folder and through the spec tools. | [SpecMcpTools](chapters/adapter/agent/SpecMcpTools.md), and [SessionCli](chapters/climcp/SessionCli.md) on its arguments | This repository | An agent with the spec tools has no `run_command`, and gets spec tools only from its checkout's server, with `by` pinned to `automatic`. The survey and the readiness judge keep `run_command`, whose argument checks let a command write a file around the server (observed before the change). |
| The factory's own code is right. | CI ([ci.yml](chapters/files/build/ci-yml.md)), and CODEOWNERS | This repository, and GitHub's branch settings | CODEOWNERS names the owner of the guards, the golden cases, the bench expectations, the allowlist, the spec server, the admin token filter and the settings. Their review is required only once branch protection on trunk requires code-owner review. |

### Readiness and the catalog

ReadinessGuard downgrades a READY verdict that cites no criterion, names no repository, or holds a contradiction in a form [CriteriaConflicts](chapters/domain/readiness/CriteriaConflicts.md) reads. It checks that the citation list is not empty, not that what it cites supports READY.

Before the catalog step, the factory records the person's request in the checkout's catalog as an ask, through the spec server. When the catalog already holds requirements, `validate_spec` has to pass first, and the issues it names are the clarification. A new project's empty catalog is not checked, because the spec server refuses every empty catalog.

[CatalogGuard](chapters/domain/readiness/CatalogGuard.md) checks the catalog agent's reply: its ids, its overlaps, and each criterion's form. A criterion has to hold given, when and then, a scenario's lines stay together as one criterion, and a criterion said twice, or an id given to two criteria, is refused. Nothing compares the request with the requirements, so a behavior the agent leaves out, or one it misreads, reaches the person who confirms the catalog, and no check before them.

The readiness judge is a live model, and its verdict on the same request varies. In one run below it asked the same question after the person had answered it.

### Approval and the spec server

`acceptance.by: user` is the spec server's mark that a person approved a requirement's words. The factory writes the catalog agent's reply through the checkout's spec server: each requirement with `requirement_create`, under the ask, and the server records `acceptance.by: automatic`. The catalog and design agents get the server's requirement tools, for reading and for writing. [AutomaticToolCallback](chapters/adapter/agent/AutomaticToolCallback.md) takes `by` out of each tool's schema and makes every agent call with `by: automatic`, so no agent can mark a requirement accepted by a person or confirm an ask. A spec tool from a server configured for the whole factory is given to no agent. After the catalog step and after the technical design, the factory calls `validate_spec`. An invalid catalog takes back what the attempt wrote, and the step fails.

The run then stops at the catalog pack's `confirm` rule: a review request that lists each ask the run wrote and its requirements. Design starts only after a person approves it. The factory then sends `requirement_decide` with `confirmed: true` and `by: user`, accepting each proposal the server accepted or left pending, and checks that the server calls each ask ready. An ask that is not ready opens a new confirm request that says why. The spec server still takes `by: user` from any caller and records no name with it, so the board's decision is where the name is.

The technical design step writes its requirements into `requirements/technical.json`, which the catalog includes, under the same ask, as `automatic`. They join the ask after the person confirmed it, and the spec server keeps the ask confirmed and ready, so no person confirms the technical requirements.

### Design

DesignGuard requires every component to cite a requirement id the requirements hold, and every acceptance criterion `AC-n` the requirements define to be cited by some component. A requirement is covered through its criteria, and a text with no criterion needs each id it defines cited. [RiskGuard](chapters/domain/design/RiskGuard.md), [TaskPlanGuard](chapters/domain/design/TaskPlanGuard.md), [TraceabilityGuard](chapters/domain/design/TraceabilityGuard.md) and [TechnicalDesignGuard](chapters/domain/design/TechnicalDesignGuard.md) compare their answers with the newest draft, which now has to cover every criterion.

### Screen, drift and improvement

The screen's model check is off by default. A [screen override](chapters/domain/run/ScreenOverride.md) records its reviewer on the board as `person:<name>`: the person the admin token names or, while the API is open, the name in the request ([AdminTokenFilter](chapters/admin/AdminTokenFilter.md)).

`GoldenSetTest` runs the two saved cases in [GoldenSet](chapters/adapter/agent/GoldenSet.md) through the readiness agent on scripted replies, so it checks the guard and the parsing, not the model, and the offline bench does the same for each pack. The canary replays the saved cases on the live models on every profile but `local`. A model that misses one, or whose reply a guard or the schema refuses, is out of routing for every agent ([ModelHealth](chapters/adapter/llm/ModelHealth.md), [ModelRouter](chapters/adapter/llm/ModelRouter.md)), and the canary's own checks still reach it, so a check that passes every case puts it back. The weekly `live.yml` workflow runs the live review suite inside the JVM, `ReviewModelJarsIT`, beside the screen's labelled texts, and the Ollama suites run on a developer's machine. CI does not wait for them, but [deploy.yml](chapters/files/build/deploy-yml.md) refuses a release tag while the latest finished run of `live.yml` on trunk did not succeed.

[ImprovementPrompts](chapters/adapter/graph/ImprovementPrompts.md) runs triage, the draft and the review on the `decision` model role, which readiness, the catalog and traceability also use, so the reviewer can be the model that produced the output under review. A `code` change may edit a `.java` file under `factory-core/src/main/java/`, except a guard or the other code that checks the factory's work, which [GitHubChangePublisher](chapters/adapter/improvement/GitHubChangePublisher.md) lists. It opens a pull request only when `git.enabled` is true, and nothing merges it.

### People and CI

A human decision records the outcome, the note, the time and who made it ([HumanDecision](chapters/domain/run/HumanDecision.md)). An answer through the admin API records `person:<name>` for a person's own token, `person:admin` for the shared token, and `person:local` while the API is open. A decision through a link records `inbox:<name>`, because each inbox gets a link of its own ([HumanLink](chapters/domain/run/HumanLink.md)). The inbox is known, and who read it is not. An expired request escalates on the next pass, not when it expires.

CI runs the tests, the coverage gate, and the check that the book matches the code. Its release job pushes a commit to trunk with `contents: write`. Whether the code owners' review is required, and who approves a production deploy, are GitHub settings this repository does not hold.

## What eight live runs showed before the changes

Eight live [ChuckSmoke](chapters/files/suites/ChuckSmokeE2EIT.md) runs on 14 Dec 2026 took the same request, on a developer machine with Ollama and spec 0.7.21. Seven reached the catalog.

- No agent wrote through the spec server. Of the seven checkouts, five logged no tool call, and those from the fifth and eighth runs each logged a single `list_requirements` read. The catalog in each was written by the factory from the catalog agent's reply, and the technical requirements by the factory's technical-design writer.
- Every requirement said `acceptance.by: user`. No person took part in any run, and ChuckSmoke required that value.
- The ask on the spec server stayed open: not confirmed, not ready. Each run that reached the catalog went on through design, because the factory did not read that state.
- Each of the seven catalogs failed `spec validate`. Every technical requirement had the type `technical_requirement`, which spec 0.7.21 refuses, and in the fourth and fifth runs every business criterion was refused as not Given/When/Then.
- The first and fourth runs wrote five business requirements, the second three, and the fifth to the eighth four each. In the first, no requirement, business or technical, held the request's clear error when the joke service fails. The design's prose mentioned it, but no criterion traced it, so no guard could see it missing. The other six covered it. The first also turned "accepts a name" into a requirement that the name is stored for processing, which the request never asked for, and carried it into a technical requirement. The sixth wrote the same requirement.
- In the third, the readiness judge asked whether a joke API belongs in a pet store repository, was told it does, and asked the same question again. The run waited for answers and never reached the catalog.
- In the fourth, every business criterion was written as a line of its own, "Given …" or "When …", and none said then. In the fifth, each scenario was split into three criteria, one for given, one for when and one for then. No guard objected to either, and the design went on from them. The technical requirements the design added were whole scenarios.
- ChuckSmoke passed six runs: the first, the second, and the fifth to the eighth. It failed the third because it answered only one question, and the fourth because no criterion said then. It checked that words such as name, joke and Chuck appear and that each business requirement's criteria, read together, hold given, when and then. It did not check that each behavior is there, and it did not run `spec validate`.

## What the run after the changes showed

ChuckSmoke now answers up to three clarifications, confirms the catalog through the admin API as `chuck`, with his own token, checks the `by` values before and after, and runs `spec validate`. It ran on the same machine with spec 0.7.21 on 14 Dec 2026.

- The first run stopped before the catalog step. The new validation found petstore-factory's empty catalog invalid, because spec 0.7.21 refuses every empty catalog, and the judge then asked whether a joke API belongs in a pet store. The run escalated as `clarification-rounds`. The check now skips a catalog with no requirement.
- The next run completed in 75 seconds. The spec server logged every write: the ask, four business and five technical requirements through `requirement_create`, one `requirement_decide`, and two `validate_spec` calls. No agent called a spec tool.
- Before the confirmation, the run waited at `awaiting-approval`, with every requirement accepted by `automatic` and the ask not confirmed. After Chuck approved, the decision recorded `person:chuck`, the business requirements `by: user`, and the ask confirmed and ready.
- The technical requirements were in `requirements/technical.json`, accepted by `automatic`, and the catalog passed `spec validate`.
- The catalog turned "replaces every occurrence of Chuck Norris … regardless of capitalization" into "all occurrences should be replaced with the name in lowercase", and the technical design carried that into a requirement and its design section. ChuckSmoke approves whatever it is shown, as a person who does not read would. No check but a reader compares the request with the requirements.

## What the spec server enforces

These were run with `spec mcp call` on a scratch checkout. On 14 Dec 2026 the same probes ran over MCP against factory-spec-mcp's jar, which answered each the same way, and its own tests hold the tagged-scenario half of the first.

- `requirement_mark_implemented` is refused unless the project's tests are green with a scenario tagged for the requirement. No agent has a tool that runs tests, so no agent can mark a requirement implemented.
- Confirming an ask with `by: automatic` is refused. With `by: user` it is accepted, the ask becomes ready, and nothing records who sent it.
- A requirement added with `by: user` is accepted while its wording findings are open, and a repeated criterion is accepted with it.
- A requirement added under an ask without `by` is accepted by `automatic`, in the root file or in an included one. One added after the ask was confirmed is accepted by `automatic` too, and the ask stays confirmed and ready.
- `validate_spec` refuses a catalog with no requirement, and reports valid a catalog whose requirements have open wording findings.

The server's tool descriptions say not to pass `by: user` on an agent's own judgment. The factory cuts each description to its first sentence to save the window ([CompactToolCallback](chapters/adapter/agent/CompactToolCallback.md)), so the models never see that rule, and it no longer needs them to: the `by` field is gone from the schema an agent reads.

The same probe ran `run_command` before the change. A `python3` command wrote the checkout's `requirements/requirements.json` without the spec server, `env sh -c` ran a shell, and a path built from `$HOME` reached outside the session folder. The agents that have the spec tools no longer get `run_command`. The survey and the readiness judge still do.

## Replacing the spec tool

The spec server was the Rust spec tool, release 0.7.21, built from a repository of its own. Its `spec validate` was the one check of the catalog whose rules this repository did not hold, so a change here could not loosen it. The factory now starts factory-spec-mcp instead, a port of the tools it uses, carried in its own jar, and the outside check is gone.

- The catalog's validity is checked by code in this repository: [Validator](chapters/specmcp/rules/Validator.md) and the ask review in [Asks](chapters/specmcp/rules/Asks.md). A change to a rule changes what the server writes and what checks it at once. CODEOWNERS names the owner of `factory-spec-mcp/`, as it names the guards', and that review binds only with branch protection.
- `RecordedSequencesTest` holds the server to the Rust tool's replies and files, byte for byte, for the factory's call sequence on an empty catalog and for a pass over every tool, refusals included, on a catalog that already holds requirements. The recordings were taken once from 0.7.21, and nothing refreshes them, so they hold the port to what the Rust tool did, not to what it does now.
- The model judgment the Rust tool's `refine_requirement` asked for when it found an installed model is not ported, and nor is its `.spec/` folder of settings, memory and logs. Wording findings come only from the deterministic rules.
- The board's `spec-release` is the name and version the server gives, such as `factory-spec-mcp 0.0.26`. Nothing pins a release, because the server is built with the factory.

## What no run here has shown

- The canary against a live model, a model taken out of routing by it, and a live golden failure.
- The weekly live suites, for the judge and for the screen's model, and a deploy refused for a red one. This review did not run them.
- A person deciding on a live run through the link page, which records the inbox.
- An improvement pull request on GitHub, and anything reviewing one.
- How production deploys are approved, and whether trunk requires the code owners' review.
- A live model writing through a spec tool. Before the changes the only calls seen were two `list_requirements` reads, and the run after them showed none.

## What changed after those runs

1. Approval: the factory and every agent write as `automatic`, and only a person's confirmation through the human gate sends `by: user`.
2. One writer: the factory writes the catalog agent's reply through the spec server, and the server's review decides what it accepts.
3. Validity: technical requirements go into `requirements/technical.json` through the server, and the catalog and technical-design steps end with `validate_spec`, failing on an invalid catalog.
4. Criteria: a scenario's lines stay together, and CatalogGuard refuses a criterion with no given, when or then, one said twice, and an id given twice.
5. Coverage: DesignGuard fails a draft that leaves a criterion uncited, and design waits until every ask the run wrote is confirmed and ready.
6. Containment: an agent with the spec tools has no `run_command`, and spec tools come only from each checkout's own server.
7. Identity: each person can have an admin token of their own, each inbox gets a link of its own, a decision records who made it or which inbox it came through, and a screen override is recorded on the board. The admin token is required on `local` too once an inbox sends notices outside the process.
8. Ownership: CODEOWNERS covers the guards, the golden cases, the bench expectations, the allowlist and the spec server, the allowlist refuses the code that checks the factory's work, and the name and version of the spec server that wrote a catalog are recorded on the board.
9. Drift: the canary is on outside `local`, a model that misses a golden case is out of routing until a check passes it, and a release tag waits for the latest weekly live run to pass.
10. ChuckSmoke: it answers repeated clarifications, confirms as a named person, checks the `by` values, and asks `validate_spec` of a spec server of its own.

[Gaps](factory-gaps.md) tracks what is still open: nothing compares the request with the requirements, the survey and the judge keep `run_command`, the spec server records no name, no check of the catalog lives outside this repository, the improvement allowlist still admits the settings files, and the code owners' review binds only with branch protection.

## Exercise

The product owner reads the catalog of a completed `CL:chuck-smoke` run. The business requirements say `acceptance.by: user`, and the technical ones `automatic`. They ask whether a person approved these requirements, whether the spec server wrote them, and whether the design covers what they asked for.

Decide what you tell them, and what you check before the design is trusted.

### Answer

A person approved the business requirements, and the run's board says who. Find the run's `confirm` request: its decision names `person:<name>`, the token holder who approved it, or `inbox:<name>`, the inbox whose link was used, which tells you where the link went but not who opened it. The spec server records `user` without a name, so the board is the only record of the person. No person approved the technical requirements: they are `automatic` by design. The spec server wrote all of them, as the only writer of the catalog, and the run's `spec-release` names it. It keeps no log in the checkout, so the catalog itself is the record. `validate_spec` passed, because the steps ended with it, and that check is the same code that wrote the catalog. The design cites every acceptance criterion, because DesignGuard requires it. That says nothing about whether the criteria say what was asked. Read the request beside the requirements and list each behavior with no requirement and each requirement that changes the request, such as the name replaced in lowercase. The confirmation is worth what the person read before approving it.
