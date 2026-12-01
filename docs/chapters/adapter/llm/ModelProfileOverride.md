# ModelProfileOverride

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelProfileOverride.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelProfileOverride.java).

## The type

One model's profile as written in `models/profiles.yml` or `factory.models.profiles`. Every field is optional, so an override changes only the fields it names.

Public surface:

- `ModelProfileOverride(Integer contextWindow, Integer maxOutputTokens, Integer numCtx, Double fillRatio, Integer maxPromptTokens, Double tokenMultiplier, Boolean sampling, Thinking thinking, Boolean nativeStructuredOutput, Boolean deprecated, Double inputUsdPerMtok, Double outputUsdPerMtok, Double cacheReadUsdPerMtok, Double cacheWriteUsdPerMtok, Double cacheWriteLongUsdPerMtok, String digest)`
- `ModelProfile applyTo(ModelProfile base)`: Fields this override names replace the base's; the rest are kept.
- `ModelProfile toProfile(String model, String source)`: A profile from this entry alone, which therefore has to name the window and the output limit.

## Training

1. What is `ModelProfileOverride` responsible for?
2. Which methods does `ModelProfileOverride` expose?
3. Which project types use `ModelProfileOverride`?

### Answers

1. One model's profile as written in `models/profiles.yml` or `factory.models.profiles`.
2. `applyTo`, `toProfile`.
3. [ModelProfiles](ModelProfiles.md) and [ModelsProperties](../../config/ModelsProperties.md).
