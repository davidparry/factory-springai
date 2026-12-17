# SessionProjection

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/SessionProjection.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/SessionProjection.java).

## The type

What a prompt reads of an advisory slice in place of its entries up to `watermark`: the newest answer to each question, each question asked and not answered since, and the entries kept as they are, all named by sequence so the prompt shows their exact text, then a narrative naming the answers a newer one replaced. It is published as one entry on `MemoryId.SESSION_VIEW`, and the entries written after its watermark are read as they are until the next projection.

Public surface:

- `SessionProjection(String slice, long watermark, int algorithm, List<Settled> ledger, List<Open> open, List<Long> kept, String narrative, String digest)`
- `static SessionProjection of(MemoryId slice, long watermark, int algorithm, List<Settled> ledger, List<Open> open, List<Long> kept, String narrative)`: A projection whose digest is computed from what it holds.
- `boolean projects(MemoryId slice)`: Whether this is a projection of `slice`.
- `List<Long> shown()`: The sequences of the entries a prompt shows, oldest first.
- `Set<Long> sources()`: Every sequence the projection names: the entries it shows and the answers they replaced.
- `List<Long> replaced()`: The answers a newer answer to the same question replaced, by sequence, oldest first.

Nested record `SessionProjection.Settled`: The newest answer to one question.

- `Settled(String subject, long sequence, List<Long> replaced)`

Nested record `SessionProjection.Open`: A question asked and not answered since.

- `Open(String subject, long sequence)`

The shared test suite for implementations is [SessionProjectionContract](../../contract/SessionProjectionContract.md).

## Training

1. What is `SessionProjection` responsible for?
2. Which methods does `SessionProjection` expose?
3. What does the test `aProjectionCoversAHeadOfAtLeastZero` cover?

### Answers

1. What a prompt reads of an advisory slice in place of its entries up to `watermark`: the newest answer to each question, each question asked and not answered since, and the entries kept as they are, all named by sequence so the prompt shows their exact text, then a narrative naming the answers a newer one replaced.
2. `of`, `projects`, `shown`, `sources`, `replaced`.
3. `aProjectionCoversAHeadOfAtLeastZero` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/SessionProjectionTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/SessionProjectionTest.java) is the first test of `SessionProjection`. It exercises the behavior named by that method: a projection covers a head of at least zero. Other tests in that file: `aProjectionReadWithoutItsListsOrNarrativeHoldsNone`, `aLongSubjectIsCutToAReadableLength`.
