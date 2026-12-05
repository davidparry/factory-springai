# CompactSettings

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/CompactSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/CompactSettings.java).

## The type

When a board slice is compacted: hide oldest visible entries once they exceed `afterTokens`, keep the newest that still fit in `keepTokens`, and append a summary of what was hidden.

Public surface:

- `CompactSettings(List<MemoryId> slices, int afterTokens, int keepTokens)`
- `static CompactSettings disabled()`: Compacts no slice.
- `static CompactSettings defaults()`: Compacts prior-qa once it passes 2000 tokens, keeping the newest entries that fit in 800.

## Training

1. What is `CompactSettings` responsible for?
2. Which methods does `CompactSettings` expose?
3. What does the test `keepTokensCannotExceedAfterTokens` cover?

### Answers

1. When a board slice is compacted: hide oldest visible entries once they exceed `afterTokens`, keep the newest that still fit in `keepTokens`, and append a summary of what was hidden.
2. `disabled`, `defaults`.
3. `keepTokensCannotExceedAfterTokens` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/CompactSettingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/CompactSettingsTest.java) is the first test of `CompactSettings`. It exercises the behavior named by that method: keep tokens cannot exceed after tokens. Other tests in that file: `bothLimitsAreAtLeastOneToken`, `disabledHasNoSlices`, `theRunsCheckpointsAreNeverCompacted`, `theSessionDirectoryIsNeverCompacted`.
