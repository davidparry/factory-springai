# RunRequest

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunRequest.java).

## The type

Starts or resumes the run for a work. The contexts are fixed at the first start; a resumed run keeps the ones it started with. The owner and risk tier are recorded on that first start when either is present.

Public surface:

- `RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier)`
- `RunRequest(WorkId work, List<ContextId> contexts)`: A request that names no owner and no risk tier.
- `static RunRequest of(WorkId work, ContextId... contexts)`

## Training

1. What is `RunRequest` responsible for?
2. Which methods does `RunRequest` expose?
3. Which project types use `RunRequest`?

### Answers

1. Starts or resumes the run for a work.
2. `of`.
3. [GraphRunDriver](../../adapter/graph/GraphRunDriver.md), [HitlController](../../hitl/HitlController.md), [IntakePump](IntakePump.md), [RunCoordinator](RunCoordinator.md), [RunDriver](RunDriver.md), [RunPass](../../adapter/graph/RunPass.md) and [ScreenOverride](ScreenOverride.md).
