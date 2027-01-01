# ImprovementReplay

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/ImprovementReplay.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/ImprovementReplay.java).

## The type

An evidence view for model calls only. None of its compaction changes the audit rows.

Public surface:

- `ImprovementReplay(List<Evidence> evidence, String fallback)`

## Training

1. What is `ImprovementReplay` responsible for?
2. How is a `ImprovementReplay` constructed?
3. What does the test `blankMetricsFallBackToTheNewestMetricsTurnAndAFailedRunNamesItsStep` cover?

### Answers

1. An evidence view for model calls only.
2. `ImprovementReplay(List<Evidence> evidence, String fallback)`
3. `blankMetricsFallBackToTheNewestMetricsTurnAndAFailedRunNamesItsStep` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/ImprovementReplayTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/ImprovementReplayTest.java) is the first test of `ImprovementReplay`. It exercises the behavior named by that method: blank metrics fall back to the newest metrics turn and a failed run names its step. Other tests in that file: `aTightBudgetClipsALongReplyAndKeepsSurrogatePairsWhole`.
