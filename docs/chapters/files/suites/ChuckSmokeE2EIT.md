# ChuckSmokeE2EIT

Integration suite in `factory-app`, package `com.davidparry.factory.e2e`. Source: [factory-app/src/integration/java/com/davidparry/factory/e2e/ChuckSmokeE2EIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/ChuckSmokeE2EIT.java).

## The suite

One live requirements pass for `CL:chuck-smoke`, which its owner confirms before design. The client prefix checks petstore-factory out under the session folder. The catalog step's requirements go into its spec catalog through the checkout's spec server, accepted by `automatic`, and the run waits for a person. Chuck confirms them with his own admin token: the decision names `person:chuck`, and the catalog records each business requirement accepted by `user` and the ask confirmed and ready. The technical design step then adds requirements to `requirements/technical.json`, accepted by `automatic`, and writes `design/technical-design.md`, and `validate_spec` passes on the catalog, asked of a spec server the test starts from the jar the factory carries. It answers up to three clarifications, because a live judge may ask again. It checks shapes and words, not coverage: a behavior of the request that no requirement holds does not fail it. It is skipped when Ollama or the git and client MCP jars are absent, so the stack suite can still run without them. Each run gets an application and a sandbox of its own: the factory remembers the catalog it wrote for petstore-factory, so a run again in the same application would find that catalog drifted.

Annotations: `@SpringBootTest`, `@ActiveProfiles({ "local", "ollama-judge", "git-mcp", "client-mcp" })`, `@Timeout(value = 20, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.

Tests:

- `aChuckSmokeRequirementIsConfirmedByItsOwnerBeforeItsDesign`: A chuck smoke requirement is confirmed by its owner before its design.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.

## Training

1. What does `ChuckSmokeE2EIT` prove?
2. Which tests does `ChuckSmokeE2EIT` run?
3. How do you run `ChuckSmokeE2EIT`?

### Answers

1. One live requirements pass for `CL:chuck-smoke`, which its owner confirms before design.
2. `aChuckSmokeRequirementIsConfirmedByItsOwnerBeforeItsDesign`.
3. `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.
