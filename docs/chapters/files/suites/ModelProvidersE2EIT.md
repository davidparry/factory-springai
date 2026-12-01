# ModelProvidersE2EIT

Integration suite in `factory-app`, package `com.davidparry.factory.e2e`. Source: [factory-app/src/integration/java/com/davidparry/factory/e2e/ModelProvidersE2EIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/ModelProvidersE2EIT.java).

## The suite

The model providers end to end: Anthropic, OpenAI and Ollama served by WireMock in their own wire formats, so every call goes through the application's Spring AI clients and provider SDKs instead of a scripted model. It runs on the aws stack's profiles and only in that leg, because the providers do not change with the stack.

Annotations: `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)`, `@ActiveProfiles(resolver = E2EStack.Profiles.class)`, `@Import(E2EStack.Beans.class)`, `@EnabledIf(value = "onTheAwsStack", disabledReason = "the providers do not change with the stack, so only the aws leg runs them")`, `@TestInstance(TestInstance.Lifecycle.PER_CLASS)`, `@TestMethodOrder(MethodOrderer.OrderAnnotation.class)`, `@DirtiesContext`, `@Timeout(value = 3, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.

Tests:

- `everyModelIsVerifiedAgainstWhatItsProviderReports`: Every model is verified against what its provider reports.
- `eachProviderServesAStepThroughItsOwnClient`: Each provider serves a step through its own client.
- `aProviderAnswering5xxHandsTheCallToTheNextModel`: A provider answering 5xx hands the call to the next model.
- `aRateLimitedModelHandsTheCallToItsFallback`: A rate limited model hands the call to its fallback.

Helpers it uses:

- [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java): Which backends this E2E run puts the application on, chosen by `-Dstack` (default `aws`).
- [ModelProviderStub](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/ModelProviderStub.java): Anthropic, OpenAI and Ollama as one WireMock container, stubbed through WireMock's admin API.

## Training

1. What does `ModelProvidersE2EIT` prove?
2. Which tests does `ModelProvidersE2EIT` run?
3. How do you run `ModelProvidersE2EIT`?

### Answers

1. The model providers end to end: Anthropic, OpenAI and Ollama served by WireMock in their own wire formats, so every call goes through the application's Spring AI clients and provider SDKs instead of a scripted model.
2. `everyModelIsVerifiedAgainstWhatItsProviderReports`, `eachProviderServesAStepThroughItsOwnClient`, `aProviderAnswering5xxHandsTheCallToTheNextModel`, `aRateLimitedModelHandsTheCallToItsFallback`.
3. `mvn verify -Pe2e` runs it: that profile's failsafe run includes `**/*E2EIT.java`. E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.
