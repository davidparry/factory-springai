# StepAttempt

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepAttempt.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepAttempt.java).

## The type

The durable record of one attempt at a step, kept in the `attempts` slice of the work's board. A success is appended in the same write as the agent's output, so a step is either done and recorded or not done at all; a failure is appended on its own.

Public surface:

- `StepAttempt(String step, String agent, int number, Result result, String failureKind, String reason, String detail, long promptTokens, long completionTokens, int modelCalls, int repairs, double costUsd, List<String> selectedIds, Double selectionConfidence, String selectionReason, String fingerprint, String outputType, String output, String model, List<String> routing, String packDigest, String profileRevision, Long sessionGeneration)`
- `static StepAttempt succeeded(AttemptContext attempt, AgentId agent, String outputType, String output)`
- `static StepAttempt failed(AttemptContext attempt, AgentId agent, StepFailure failure)`
- `List<NewEntry> entries(MemoryCodec codec, MemoryPackManifest pack)`: What records this attempt on the board: this record in the `attempts` slice, then `pack`, the manifest it names, in the `memory-packs` slice when there is one.
- `boolean succeeded()`
- `StepFailure failure()`: The failure this attempt recorded, or `null` for a success.
- `long tokens()`
- `AttemptReport report()`: The attempt's report rebuilt from this record, so the next attempt can reuse what it chose.
- `String toString()`

Nested enum `StepAttempt.Result`:

- `SUCCEEDED`
- `FAILED`

## Training

1. What is `StepAttempt` responsible for?
2. Which methods does `StepAttempt` expose?
3. What does the test `aSuccessKeepsItsCostItsChoiceAndItsOutputThroughTheBoardCodec` cover?

### Answers

1. The durable record of one attempt at a step, kept in the `attempts` slice of the work's board.
2. `succeeded`, `failed`, `entries`, `failure`, `tokens`, `report`, `toString`.
3. `aSuccessKeepsItsCostItsChoiceAndItsOutputThroughTheBoardCodec` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepAttemptTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepAttemptTest.java): A success keeps its `AttemptReport`'s usage, cost and memory choice, and its output, through a round trip in the board codec. Other tests in that file: `aFailureRebuildsItsClassAndItsTextStaysOutOfToString`, `aRecordWrittenBeforeCostsExistedReadsAsCostingNothing`, `anAttemptIsNumberedFromOneAndCarriesWhatItsResultNeeds`, `aRecordWithoutAChoiceOrRoutingHasNoneAndAChoiceWithoutConfidenceIsNotReused`, `anAttemptNamesTheMemoryPackItsLatestCallWasGivenAndCarriesItsManifest`, `aFailedAttemptKeepsTheChoiceItMadeAndNamesItsFailure`.
