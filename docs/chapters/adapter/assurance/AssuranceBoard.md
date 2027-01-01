# AssuranceBoard

Package `com.davidparry.factory.adapter.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/assurance/AssuranceBoard.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/assurance/AssuranceBoard.java).

## The type

What assurance keeps on a run's board, in the `governance` slice, which is execution control and is archived with the run: the mark that the run is assured, each judgment and each violation. Security reports and the selection are the outputs of their steps.

Public surface:

- `MemoryId SLICE = MemoryId.GOVERNANCE`
- `static boolean assured(BoardView board)`
- `static boolean autoApprove(BoardView board)`: Whether this run accepts a critical proposal without a person; true when the board has no policy.
- `static void record(RunBoard board, MemoryCodec codec, Object value)`
- `static Summary summary(RunBoard board, MemoryCodec codec)`: Everything assurance recorded for the run, oldest first.
- `static SecurityReport report(RunBoard board, RecordedAttempt recorded)`: The report a successful security attempt stored.

Nested record `AssuranceBoard.Summary`:

- `Summary(boolean assured, List<Judged> judgments, List<SecurityReport> security, List<Selection> selections, List<Violation> violations)`

## Training

1. What is `AssuranceBoard` responsible for?
2. Which methods does `AssuranceBoard` expose?
3. What does the test `theSummaryReadsTheMarkTheJudgmentsAndTheOutputs` cover?

### Answers

1. What assurance keeps on a run's board, in the `governance` slice, which is execution control and is archived with the run: the mark that the run is assured, each judgment and each violation.
2. `assured`, `autoApprove`, `record`, `summary`, `report`.
3. `theSummaryReadsTheMarkTheJudgmentsAndTheOutputs` in [factory-core/src/test/java/com/davidparry/factory/adapter/assurance/AssuranceBoardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/assurance/AssuranceBoardTest.java) is the first test of `AssuranceBoard`. It exercises the behavior named by that method: the summary reads the mark the judgments and the outputs. Other tests in that file: `aReviewTheAgentRecordedIsReadAsTheCheckpointReport`.
