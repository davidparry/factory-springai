# PromptUsage

Package `com.davidparry.factory.domain.model`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/model/PromptUsage.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/model/PromptUsage.java).

## The type

The prompt tokens of one or more model calls, split by how the provider bills them: read fresh, read from its prompt cache, or written to that cache for the default lifetime or the longer one a request can ask for. `total()` is every token the model read, which is what windows, budgets and calibration count.

Public surface:

- `PromptUsage(long uncached, long cacheRead, long cacheWrite, long cacheWriteLong)`
- `PromptUsage NONE = new PromptUsage(0, 0, 0, 0)`
- `static PromptUsage uncached(long tokens)`: A prompt read without the cache, as every prompt is on a provider that reports none.
- `long total()`
- `PromptUsage plus(PromptUsage other)`

## Training

1. What is `PromptUsage` responsible for?
2. Which methods does `PromptUsage` expose?
3. What does the test `theTotalIsEveryTokenTheModelRead` cover?

### Answers

1. The prompt tokens of one or more model calls, split by how the provider bills them: read fresh, read from its prompt cache, or written to that cache for the default lifetime or the longer one a request can ask for.
2. `uncached`, `total`, `plus`.
3. `theTotalIsEveryTokenTheModelRead` in [factory-core/src/test/java/com/davidparry/factory/domain/model/PromptUsageTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/model/PromptUsageTest.java) is the first test of `PromptUsage`. It exercises the behavior named by that method: the total is every token the model read. Other tests in that file: `callsAddUpPartByPart`, `refusesANegativePart`.
