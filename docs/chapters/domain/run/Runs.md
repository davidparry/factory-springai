# Runs

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/Runs.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/Runs.java).

## The type

Starts, answers and reads the run of each work. A run is one agent process whose id is its work, so a second start of a work that has a run reads that run instead of starting another.

Public surface:

- `RunResult start(RunRequest request, String requirements)`: Starts the run for `request.work()` from `requirements` and drives it until it waits or ends.
- `RunResult answer(WorkId work, String text)`: Records `text` as the answer to the questions the run waits on, and drives it again.
- `RunResult resume(WorkId work)`: Drives a waiting run again after a person decided, from where it waits.
- `Optional<RunState> state(WorkId work)`: Where the run on `work` stands now, or empty when the work has none.
- `Optional<RunGovernance> governance(WorkId work)`: Who answers for the run on `work` and its risk tier, or empty when it has no run or recorded neither.
- `Optional<List<Object>> board(WorkId work)`: Every object the run on `work` can see on its blackboard, oldest first, or empty when the work has no run.

Implemented by [EmbabelRuns](../../adapter/pass/EmbabelRuns.md).

## Training

1. What is `Runs` responsible for?
2. Which methods does `Runs` expose?
3. Which classes implement `Runs`?

### Answers

1. Starts, answers and reads the run of each work.
2. `start`, `answer`, `resume`, `state`, `governance`, `board`.
3. `EmbabelRuns`.
