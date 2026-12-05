# ModelProfile

Package `com.davidparry.factory.domain.model`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/model/ModelProfile.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/model/ModelProfile.java).

## The type

What one model can hold and accept, so an agent budgets its prompt against the model's real window instead of assuming an unlimited one.

Public surface:

- `ModelProfile(String model, int contextWindow, int maxOutputTokens, Integer numCtx, Double fillRatio, Integer maxPromptTokens, double tokenMultiplier, boolean sampling, Thinking thinking, boolean nativeStructuredOutput, boolean deprecated, Double inputUsdPerMtok, Double outputUsdPerMtok, Double cacheReadUsdPerMtok, Double cacheWriteUsdPerMtok, Double cacheWriteLongUsdPerMtok, String digest)`
- `double DEFAULT_FILL_RATIO = 0.5`
- `boolean priced()`: Whether the profile has prices, so its calls can be costed and it can carry a dollar budget.
- `boolean cachePriced(boolean longWrites)`: Whether the cache has prices of its own: for what a call reads, and for what it writes for the short lifetime or, with `longWrites`, the long one.
- `long costMicros(PromptUsage prompt, long completionTokens)`: What a call with these tokens costs in micro-dollars at the list prices; 0 when unpriced.
- `int window()`: The window one request may use: the provider's, or the smaller one pinned through num-ctx.
- `int usable()`: Tokens one call may occupy, prompt and reserved output together.
- `ModelProfile withNumCtx(Integer pinned)`: The same model with a different pinned window; `null` serves the provider's whole window.
- `static Builder builder(String model)`

Nested class `ModelProfile.Builder`:

- `Builder contextWindow(int contextWindow)`
- `Builder maxOutputTokens(int maxOutputTokens)`
- `Builder numCtx(Integer numCtx)`
- `Builder fillRatio(Double fillRatio)`
- `Builder maxPromptTokens(Integer maxPromptTokens)`
- `Builder tokenMultiplier(double tokenMultiplier)`
- `Builder sampling(boolean sampling)`
- `Builder thinking(Thinking thinking)`
- `Builder nativeStructuredOutput(boolean nativeStructuredOutput)`
- `Builder deprecated(boolean deprecated)`
- `Builder prices(Double inputUsdPerMtok, Double outputUsdPerMtok)`
- `Builder cachePrices(Double readUsdPerMtok, Double writeUsdPerMtok, Double writeLongUsdPerMtok)`
- `Builder digest(String digest)`
- `ModelProfile build()`

## Training

1. What is `ModelProfile` responsible for?
2. Which methods does `ModelProfile` expose?
3. What does the test `thePinnedWindowCapsTheServedOne` cover?

### Answers

1. What one model can hold and accept, so an agent budgets its prompt against the model's real window instead of assuming an unlimited one.
2. `priced`, `cachePriced`, `costMicros`, `window`, `usable`, `withNumCtx`, `builder`.
3. `thePinnedWindowCapsTheServedOne` in [factory-core/src/test/java/com/davidparry/factory/domain/model/ModelProfileTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/model/ModelProfileTest.java) is the first test of `ModelProfile`. It exercises the behavior named by that method: the pinned window caps the served one. Other tests in that file: `halfTheWindowIsUsableWhenNothingElseIsSaid`, `aPromptCapAloneBoundsTheWholeWindow`, `theTighterOfRatioAndCapWins`, `aCallIsCostedInMicroDollarsFromItsTokens`, `eachPartOfAPromptIsCostedAtItsOwnPrice`, `aCachePriceLeftOutIsTheInputPrice`, `refusesCachePricesWithoutListPricesOrBelowNothing`, `refusesHalfAPriceOrANegativeOne`, `aBuildIsPinnedByItsWholeSha256`, `refusesAPinnedWindowLargerThanTheModelServes`, `refusesNonsenseLimits`, `aProfileCanSayItsProviderHasDeprecatedTheModel`.
