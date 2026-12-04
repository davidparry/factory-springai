# RunArchive

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunArchive.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunArchive.java).

## The type

Stores what a completed run's blackboard held for one work as one object. Local runs keep a no-op: the run's process is the record.

Public surface:

- `void store(WorkId work, String body)`: Keeps `body`, a summary of a completed run and its blackboard, as the archive of `work`.
- `Optional<String> read(WorkId work)`: The body stored for `work`, or empty when there is none.
- `static RunArchive none()`: An archive that keeps nothing, for local runs.

Implemented by [ObjectRunArchive](../../adapter/archive/ObjectRunArchive.md).

## Training

1. What is `RunArchive` responsible for?
2. Which methods does `RunArchive` expose?
3. What does the test `theLocalArchiveKeepsNothingBecauseTheProcessIsTheRecord` cover?

### Answers

1. Stores what a completed run's blackboard held for one work as one object.
2. `store`, `read`, `none`.
3. `theLocalArchiveKeepsNothingBecauseTheProcessIsTheRecord` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunArchiveTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunArchiveTest.java) is the first test of `RunArchive`. It exercises the behavior named by that method: the local archive keeps nothing because the process is the record.
