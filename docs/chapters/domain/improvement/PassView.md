# PassView

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/PassView.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/PassView.java).

## The type

One recorded pass, as the admin API lists it. `state` is `OPEN` while the pass is still being written, `PENDING` once it has stopped and is waiting to be judged, and `JUDGED` after its judgments are stored. `status` is the factory status the pass stopped in, or `null` while it is still open.

Public surface:

- `PassView(UUID id, WorkId work, RunStatus status, String state, Instant opened, String metrics)`

## Training

1. What is `PassView` responsible for?
2. How is a `PassView` constructed?
3. Which project types use `PassView`?

### Answers

1. One recorded pass, as the admin API lists it.
2. `PassView(UUID id, WorkId work, RunStatus status, String state, Instant opened, String metrics)`
3. [AdminController](../../admin/AdminController.md), [ImprovementStore](ImprovementStore.md), [InMemoryImprovementStore](../../adapter/improvement/InMemoryImprovementStore.md), [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md) and [LocalChangeBackfill](../../adapter/improvement/LocalChangeBackfill.md).
