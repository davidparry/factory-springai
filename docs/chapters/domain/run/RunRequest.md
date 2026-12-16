# RunRequest

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunRequest.java).

## The type

Starts or resumes the run for a work. The contexts are fixed at the first start; a resumed run keeps the ones it started with. The owner and risk tier are recorded on that first start when either is present. `application` is a local directory or a public git URL, fixed at the first start the way the contexts are, and empty when the run names none.

Public surface:

- `RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier, String application)`
- `RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier)`: A request that names no application.
- `RunRequest(WorkId work, List<ContextId> contexts)`: A request that names no owner, no risk tier and no application.
- `static RunRequest of(WorkId work, ContextId... contexts)`
- `RunRequest at(String application)`: This request pointed at `application`.

## Training

1. What is `RunRequest` responsible for?
2. Which methods does `RunRequest` expose?
3. Which project types use `RunRequest`?

### Answers

1. Starts or resumes the run for a work.
2. `of`, `at`.
3. [EmbabelRuns](../../adapter/pass/EmbabelRuns.md), [IntakePump](IntakePump.md), [Runs](Runs.md) and [ScreenOverride](../../adapter/pass/ScreenOverride.md).
