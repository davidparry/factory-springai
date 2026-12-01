# DesignAnthropicIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/DesignAnthropicIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/DesignAnthropicIT.java).

## The suite

The component draft on Anthropic's API: a smoke test that the real provider accepts the request this application builds, answers in JSON our records parse, and reads back from its prompt cache what an earlier call wrote, at the prices the budgets are kept at.

Annotations: `@SpringBootTest`, `@EnabledIfSystemProperty(named = "live.anthropic", matches = "true", disabledReason = "it spends real tokens; run it with mvn verify -Panthropic")`, `@TestInstance(TestInstance.Lifecycle.PER_CLASS)`, `@Timeout(value = 3, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Panthropic` runs it: that profile's failsafe run includes `**/*AnthropicIT.java`. Smoke test of the design model on Anthropic's API.

Tests:

- `anthropicAgreesWithTheDesignProfile`: Anthropic agrees with the design profile.
- `theDraftParsesAndTheCallIsReported`: The draft parses and the call is reported.
- `aRepeatedPromptIsReadFromTheCacheAndCostsTheSameEverywhere`: The same long requirement drafted twice inside the cache's five minutes: the first call writes its prompt to the cache and the second reads it back.

Helpers it uses:

- [AnthropicApi](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/AnthropicApi.java): Anthropic's API as this application reaches it, for the opt-in smoke test.

## Training

1. What does `DesignAnthropicIT` prove?
2. Which tests does `DesignAnthropicIT` run?
3. How do you run `DesignAnthropicIT`?

### Answers

1. The component draft on Anthropic's API: a smoke test that the real provider accepts the request this application builds, answers in JSON our records parse, and reads back from its prompt cache what an earlier call wrote, at the prices the budgets are kept at.
2. `anthropicAgreesWithTheDesignProfile`, `theDraftParsesAndTheCallIsReported`, `aRepeatedPromptIsReadFromTheCacheAndCostsTheSameEverywhere`.
3. `mvn verify -Panthropic` runs it: that profile's failsafe run includes `**/*AnthropicIT.java`. Smoke test of the design model on Anthropic's API.
