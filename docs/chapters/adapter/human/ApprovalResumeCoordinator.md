# ApprovalResumeCoordinator

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/ApprovalResumeCoordinator.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/ApprovalResumeCoordinator.java).

## The type

Both answer APIs and the recovery worker submit through the same coordinator.

Public surface:

- `ApprovalResumeCoordinator(MemoryStore memory, MemoryCodec codec, PassLocks locks, RunDriver runs, Executor executor)`
- `void wake(HumanDesk.Decided decided)`: A recorded or replayed answer wakes its work without changing the desk's result.
- `void retryPending()`: Schedules work left by a previous process or an unsuccessful execution in this one.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ApprovalResumeCoordinator uses `Logger` in this file.

## Training

1. What is `ApprovalResumeCoordinator` responsible for?
2. Which methods does `ApprovalResumeCoordinator` expose?
3. Which project types use `ApprovalResumeCoordinator`?

### Answers

1. Both answer APIs and the recovery worker submit through the same coordinator.
2. `wake`, `retryPending`.
3. [ApprovalResumeWorker](../../hitl/ApprovalResumeWorker.md), [HitlApiConfig](../../hitl/HitlApiConfig.md), [HitlController](../../hitl/HitlController.md) and [HumanRequestController](../../admin/HumanRequestController.md).
