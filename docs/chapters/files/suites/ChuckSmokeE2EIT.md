# ChuckSmokeE2EIT

Integration suite in `factory-app`, package `com.davidparry.factory.e2e`. Source: [factory-app/src/integration/java/com/davidparry/factory/e2e/ChuckSmokeE2EIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/ChuckSmokeE2EIT.java).

## The suite

One live run of a pet adoption request for `CL:petstore-smoke` through every step of the graph, which its owner confirms before design. The client id's `CL` prefix looks up petstore-factory, the pet store the request is about, and the run checks it out under the session folder. The architecture survey reads that checkout and the readiness judge calls the request ready; the test answers up to three clarifications, because a live judge may ask anyway. The catalog step's requirements go into the checkout's spec catalog through its spec server, accepted by `automatic`, and the run waits for a person. Chuck confirms them with his own admin token: the decision names `person:chuck`, and the catalog records each business requirement accepted by `user` and the ask confirmed and ready. The component draft, the risks, the task plan and the traceability report follow, each tracing the criteria the draft cites. The design review reads them against the checkout and may send the components or the task plan back for another round; a last round that still asks for changes waits for a person, and Chuck approves it unread. The technical design adds requirements to `requirements/technical.json`, accepted by `automatic`, and writes `design/technical-design.md`. A technology choice it leaves open waits for a person, and Chuck approves it unread. A requirement it writes that the spec server holds back leaves the ask not ready, and the run asks Chuck to confirm the catalog again: only his approval of that request records it accepted by `user`. The test branch then wires Cucumber into petstore-factory, writes a feature tagged with each requirement it covers, unit tests tagged the same and the stubs or methods they call, and runs them with this host's build: the run is RED, its new tests failing on a stub's `UnsupportedOperationException`. The architecture review reads them against the requirements, the design and the code they touch, and may send the scenarios or the tests back for another round; a final review that still asks for changes waits for a person, and Chuck approves that unread too. After development the same approved tests must pass verification, the judge and final architecture review must agree, and the catalog must mark the requirements implemented. The test asks its own spec server to validate that catalog. It runs only with `-Dlive.delivery.profile=local-ollama-chuck`; once selected, missing models or MCP jars fail the test. Each run gets an application and a sandbox of its own: the factory remembers the catalog it wrote for petstore-factory, so a run again in the same application would find that catalog drifted.

Annotations: `@SpringBootTest`, `@ActiveProfiles({ "local", "ollama-judge", "git-mcp", "client-mcp" })`, `@EnabledIfSystemProperty(named = "live.delivery.profile", matches = "local-ollama-chuck")`, `@Timeout(value = 30, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.

Tests:

- `anAdoptionRequestRunsEveryStepAndItsOwnerConfirmsTheCatalogBeforeDesign`: An adoption request runs every step and its owner confirms the catalog before design.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `ChuckSmokeE2EIT` prove?
2. Which tests does `ChuckSmokeE2EIT` run?
3. How do you run `ChuckSmokeE2EIT`?

### Answers

1. One live run of a pet adoption request for `CL:petstore-smoke` through every step of the graph, which its owner confirms before design.
2. `anAdoptionRequestRunsEveryStepAndItsOwnerConfirmsTheCatalogBeforeDesign`.
3. `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.
