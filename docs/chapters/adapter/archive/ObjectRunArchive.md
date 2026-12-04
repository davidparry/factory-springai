# ObjectRunArchive

Package `com.davidparry.factory.adapter.archive`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/archive/ObjectRunArchive.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/archive/ObjectRunArchive.java).

## The type

The `RunArchive` used when the archive backend is not `local`: one object per work in the `factory.archive.bucket` bucket, keyed by the work id. The body is the summary of the completed run and its blackboard that the caller already built; a missing body is stored as empty text.

Public surface:

- `ObjectRunArchive(ObjectStore objects, String bucket)`
- `void store(WorkId work, String body)`
- `Optional<String> read(WorkId work)`

## Training

1. What is `ObjectRunArchive` responsible for?
2. Which methods does `ObjectRunArchive` expose?
3. What does the test `aSnapshotIsStoredUnderItsWorkInTheArchiveBucket` cover?

### Answers

1. The `RunArchive` used when the archive backend is not `local`: one object per work in the `factory.archive.bucket` bucket, keyed by the work id.
2. `store`, `read`.
3. `aSnapshotIsStoredUnderItsWorkInTheArchiveBucket` in [factory-core/src/test/java/com/davidparry/factory/adapter/archive/ObjectRunArchiveTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/archive/ObjectRunArchiveTest.java) is the first test of `ObjectRunArchive`. It exercises the behavior named by that method: a snapshot is stored under its work in the archive bucket. Other tests in that file: `aMissingBodyIsStoredEmpty`, `aWorkNeverArchivedReadsEmpty`, `anArchiveNeedsABucket`.
