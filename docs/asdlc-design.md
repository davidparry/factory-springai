# Designing from a ready verdict

Readiness for `REQ-1` has stored `READY`, and the criteria list cites `AC-1`. The factory now has one sequence left, and it will not skip ahead inside it. You are going to walk that sequence until either the run completes or a guard stops a step.

[FactoryRoute](chapters/adapter/graph/FactoryRoute.md) runs the catalog step and then five design agents, each once, at attempt 1, and the first design agent waits until a person has confirmed the requirements the catalog step wrote. Every design agent reads the requirements on the board. The task plan, traceability and the technical design also read the component draft their answers are checked against. The design packs write no memory slice. The runtime records each structured output as the succeeded step, and the next guard reads that record. [Design branch](chapters/files/features/design-branch-feature.md) is the specification.

## The catalog step

`requirements.catalog` turns the READY story into requirements in the checkout's `requirements/requirements.json`, the catalog the spec server reads and writes, and the criteria of the requirements it added are posted on the board for the design agents. Before the agent runs, the factory records the person's request in that catalog as an ask, once the spec server finds the catalog valid. The agent has the [spec server's tools](chapters/adapter/agent/SpecMcpTools.md) to write requirements under the ask, every call as `automatic`. When it wrote none, the factory writes each requirement of its reply there itself, through [SpecCalls](chapters/adapter/readiness/SpecCalls.md) and also as `automatic`, and then has the server run `validate_spec`. A call the server refuses, or a catalog it finds invalid, takes back everything the attempt wrote and fails the attempt as `spec-refused`. [CatalogGuard](chapters/domain/readiness/CatalogGuard.md) checks the reply first: its ids, its overlaps, and that each scenario names a given, a when and a then. It does not compare the reply with the person's request.

The run then waits with `awaiting-approval` at the catalog pack's `confirm` rule, whose page shows each ask and the requirements under it. When a person approves, the factory sends the spec server `by: user` for each of those requirements and confirms the ask, and an ask the server still finds not ready asks again, with the server's reasons. `needs-info` runs the catalog step again with the person's note. [Asking a person](asdlc-human-review.md) covers the request.

## The five steps

1. `design.components` receives the requirements. [DesignGuard](chapters/domain/design/DesignGuard.md) requires at least one component, and every component must cite a requirement id. When the board holds requirements, every cited id has to appear in that text, and every acceptance criterion the text defines has to be cited by some component. A text that defines no criterion needs every id it defines cited instead. A draft that breaks a rule fails the attempt as `schema-invalid`. The step can be retried. The risks agent is not started on a draft the guard refused.
2. `design.risks` receives the same requirements. [RiskGuard](chapters/domain/design/RiskGuard.md) refuses a blank risk and a risk listed twice, and requires each risk to name an id a later step can trace it to: a component of the newest draft, a requirement that draft cites, or a requirement the newest requirements define. A list that breaks a rule fails the attempt as `schema-invalid`.
3. `design.task-plan` receives the requirements and the component draft. [TaskPlanGuard](chapters/domain/design/TaskPlanGuard.md) requires every task to cite a requirement id that a component on the newest draft cites. A task that cites any other id, or a board with no draft, fails the attempt as a semantic `traceability` failure. The step's own retry can mend the plan. The traceability agent is not asked to bless a plan the guard refused.
4. `traceability` receives the requirements and the component draft. [TraceabilityGuard](chapters/domain/design/TraceabilityGuard.md) requires the report to cover exactly the draft's requirement ids, and every task in the newest plan to cite an id on that draft. A mismatch fails the attempt as `traceability`. The driver records the run `failed` with that reason and counts `app.ai.guardrail.violation` for the rule `traceability`.
5. `design.technical` receives the requirements, the component draft and the survey's reading of the application. [TechnicalDesignGuard](chapters/domain/design/TechnicalDesignGuard.md) requires a design and at least one requirement with a title, a story, and a given, a when and a then. Every change must cite a requirement id the newest draft cites, and an open choice the survey already settled is refused. A design that breaks a rule fails the attempt as `schema-invalid`. An accepted design's requirements are written through the spec server into `requirements/technical.json`, under the ask the catalog step recorded and as `automatic`, and the server then runs `validate_spec`. The server's own review decides which of them it accepts. One it leaves pending does not fail the step, and the ask is not ready while it stays pending. A call it refuses, or a catalog it finds invalid, takes back what the attempt wrote and fails the attempt as `spec-refused`. The design itself is written to `design/technical-design.md` in the checkout, with a section for each of those requirements after it. No person confirms the technical requirements. The pack asks a person when the step fails, such as when the application cannot be read, and when the design leaves a technology choice open.

When the technical design has succeeded, the route has nothing left. The run is `completed`, the board is archived, a status notice is published, and the completed run may propose what it learned into its contexts. That proposal is in [What the next pass is allowed to remember](asdlc-memory.md).

## What the guards do not check

The guards on this page check that the outputs cover the requirements on the board and agree with each other. DesignGuard requires every acceptance criterion to be cited by a component, and the later guards compare their answers with that draft, so a criterion stays traced through the risks, the plan, the traceability report and the technical design. None of them checks that a component does what its criterion asks, or that the requirements say what the person asked for. A behavior the catalog leaves out, or a requirement that misreads the request, is caught only by the person who confirms the catalog.

In a live ChuckSmoke run on 14 Dec 2026, the request asked for a clear error when the joke service fails. No requirement held it, business or technical. The technical design's prose mentions it, but no criterion traces it, and the run completed. [Who checks the factory's assumptions](asdlc-verification.md) lists the other assumptions that no step checks.

## What you see

The run page shows one succeeded step per agent, in the order above, and the metrics line names the status and the reason. A failure on the task-plan step shows reason `traceability` on that step, with no traceability step beside it. A failure on the traceability step shows the same reason and a guardrail count. `completed` is the status that means all five outputs are on the board. It does not mean they cover everything the person asked for.

## Exercise

The component draft cites `REQ-1`. The task-plan model adds a task that cites `REQ-9`.

Decide which agent runs next, and what must not be recorded as `completed`.

### Answer

`design.task-plan` fails with reason `traceability`. `traceability` does not run on that plan. The run is not `completed`, and it is not archived. A retry of the task-plan step can replace the plan with one whose tasks cite `REQ-1`. A plan that still cites `REQ-9` when retries are exhausted stops the pass as `failed`. The traceability agent never receives it.
