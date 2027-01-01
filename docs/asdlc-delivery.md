# Delivering a verified change

A caller posted the pet adoption requirements. The run surveyed the checkout, reviewed security, judged readiness, wrote and confirmed the catalog, designed and selected a component option, reviewed the design, wrote the technical design, and wrote tests that [failed for the missing behavior](asdlc-tests.md). `architecture.review` accepted that RED round. That is the starting point for implementation. It shows the tests can go RED; it does not show that the behavior works or that a requirement can be marked implemented.

## Stages after RED

1. **`development.implement` proposes production changes.** The agent reads the story, confirmed requirements, technical design, reviewed scenarios and tests, RED failures, and scoped source. It proposes the smallest Java change that implements the cited requirements, or names the exact requirement, scenario, or test that prevents it from proceeding. The factory applies the proposed edits only under the affected unit's production source roots. The agent has no tool to write files or execute a command. Test, spec, and build-file edits are refused. The checkout journal lets the factory restore replaced edits. The recorded paths and diff come from the checkout against the approved RED baseline; an empty change or a summary that disagrees with that diff is refused.
2. **`build.check` runs the affected builds.** This is a deterministic step with no model call. The spec server's fixed runner runs Maven `verify` or Gradle `check` in the same container as the earlier test runs, offline against the checkout cache, and enforces the client's configured build and coverage checks. Fresh test reports must show that every previously RED test ran and passed. A successful process exit by itself is not GREEN: a missing, skipped, stale, or unavailable result does not count. The outcome is recorded against the candidate fingerprint.
3. **`security.review` at the code checkpoint** reads the applied change and the GREEN build. A critical finding with a proposal becomes the first requirement: automatically when both `factory.assurance.security-review.auto-approve` and the pack's `auto-approve` are true, or by a person when either is off. An unfixed critical finding still blocks a later checkpoint. `factory.assurance.enabled: false` skips this checkpoint and the others.
4. **`development.validate` judges the applied change.** A separate, read-only judge uses the `decision` model, which runs in the JVM with ModelJars in the default configuration. It checks that the actual diff implements the requested behavior without unrelated changes. Its verdict cites the diff, the acceptance criteria, and the reviewed tests; missing or invalid references are rejected. This is a semantic check, not a test result. The judge cannot certify that tests ran, waive a failed build, or mark a requirement implemented.
5. **`architecture.delivery-review` reviews the same candidate.** A separate, read-only architecture review checks the applied change against the approved design and considers the build evidence. It can send the work back. Completion requires the accepted implementation, build results, and final approval to refer to the current candidate. An assured run then takes the acceptance checkpoint. Only then does the factory mark this run's verified requirements implemented through spec MCP and complete. A verified change is still in the run's checkout; completion does not push or merge it.

## What goes back and what waits

- **A scenario is wrong:** return to `tests.scenarios`, then run `tests.unit` and `architecture.review` again. **Only a unit test is wrong:** return to `tests.unit`, keeping the scenarios. In either case delivery needs fresh RED evidence and a new test review.
- **The requirement is wrong or unclear:** pause for a person with actionable feedback naming the requirement or criterion, the problem, and what needs to change. The development agent does not rewrite it. A person uses [needs-info](asdlc-human-review.md#when-delivery-finds-a-requirement-defect) to supply corrected criteria, or rejects the run. The revised wording goes through catalog confirmation again before the dependent design, tests, and delivery work reruns. The earlier approval applies only to the wording it showed.
- **The implementation or its fit with the design is wrong:** return to `development.implement` with the finding or failure. The replacement needs its own build, code checkpoint, decision, and architecture review.
- **Verification is unavailable:** the run cannot deliver. Without a recorded RED baseline it cannot begin verified development; without a runnable build it cannot verify an applied implementation. A person's or model's assertion of success is not a substitute. The shipped `cloudfoundry` profile keeps client build execution off. Without Docker, a container run is unverified in the same way.

Send-backs are bounded by `factory.runs.max-review-rounds` and the run's other limits. When there is no round left, the run stops without delivery. Superseded edits and evidence cannot approve a replacement or be taken as success after a resume.

## What to inspect

In the admin [Workflow](asdlc-operate.md#where-each-decision-shows-up), follow the step attempts and any request for a person. Match the changed paths and checkout diff, the build result and test identities, the code security report, the decision judge's citations, and the final architecture review to the same candidate. The RED evidence is also needed: a build that passes by omitting the failing test does not verify the behavior. Client projects keep their own configured coverage gates; the factory reactor's [aggregate coverage gate](../README.md#tests) applies to the factory itself.

## Exercise

The proposed adoption change builds, Maven exits successfully, but the XML results show the previously RED adoption test was skipped. The later judge and final reviewer could still read the diff and agree that it looks right. Can the factory mark the requirement implemented?

### Answer

No. The candidate has no GREEN evidence for the adoption test. Fix the cause of the skip and obtain fresh results in which the test ran and passed, then review that verified candidate. If the runner cannot obtain those results, the change remains unverified.
