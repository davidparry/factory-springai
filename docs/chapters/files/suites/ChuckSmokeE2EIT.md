# ChuckSmokeE2EIT

Integration suite in `factory-app`, package `com.davidparry.factory.e2e`. Source: [factory-app/src/integration/java/com/davidparry/factory/e2e/ChuckSmokeE2EIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/ChuckSmokeE2EIT.java).

## The suite

One live requirements pass for `CL:chuck-smoke`. The client prefix checks petstore-factory out under the session folder, and the catalog writes the person's business requirements into `requirements/requirements.json` there, then the technical design step adds technical requirements to that document and writes `design/technical-design.md`. It is skipped when Ollama or the MCP jars are absent, so the stack suite can still run without them.

Annotations: `@SpringBootTest`, `@ActiveProfiles({ "local", "ollama-judge", "git-mcp", "client-mcp" })`, `@Timeout(value = 15, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.

Tests:

- `aChuckSmokeRequirementIsCheckedOutAndSavedAsUserRequirements`: A chuck smoke requirement is checked out and saved as user requirements.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.

## Training

1. What does `ChuckSmokeE2EIT` prove?
2. Which tests does `ChuckSmokeE2EIT` run?
3. How do you run `ChuckSmokeE2EIT`?

### Answers

1. One live requirements pass for `CL:chuck-smoke`.
2. `aChuckSmokeRequirementIsCheckedOutAndSavedAsUserRequirements`.
3. `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.
