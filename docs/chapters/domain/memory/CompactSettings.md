# CompactSettings

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/CompactSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/CompactSettings.java).

## The type

Which board slices are compacted and when: once a slice's visible entries exceed `afterTokens`, with `keepTokens` bounding what stands in for the entries left out.

Public surface:

- `CompactSettings(List<MemoryId> slices, int afterTokens, int keepTokens)`
- `static CompactSettings disabled()`: Compacts no slice.
- `static CompactSettings defaults()`: Compacts prior-qa once it passes 2000 tokens, with 800 for what stands in for the entries left out.

## Training

1. What is `CompactSettings` responsible for?
2. Which methods does `CompactSettings` expose?
3. What does the test `theAttemptsARunResumesFromAreNeverCompacted` cover?

### Answers

1. Which board slices are compacted and when: once a slice's visible entries exceed `afterTokens`, with `keepTokens` bounding what stands in for the entries left out.
2. `disabled`, `defaults`.
3. `theAttemptsARunResumesFromAreNeverCompacted` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/CompactSettingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/CompactSettingsTest.java): E2: a run resumes and routes from its attempts, so a summary in their place would lose the run. Other tests in that file: `keepTokensCannotExceedAfterTokens`, `bothLimitsAreAtLeastOneToken`, `disabledHasNoSlices`, `theDefaultsCompactTheAdvisoryAnswersOnly`, `theRunsCheckpointsAreNeverCompacted`, `theSessionDirectoryIsNeverCompacted`, `noSliceButAnAdvisoryOneIsCompacted`, `aSliceNoOneListedIsNotCompacted`.
