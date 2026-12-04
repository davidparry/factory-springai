# RunGovernance

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunGovernance.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunGovernance.java).

## The type

Who is accountable for a run, and the `RiskTier` it was started at. Written once, on the `governance` slice, at the run's first start. A board from before this record existed has no slice.

Public surface:

- `RunGovernance(String owner, RiskTier tier)`

## Training

1. What is `RunGovernance` responsible for?
2. How is a `RunGovernance` constructed?
3. Which project types use `RunGovernance`?

### Answers

1. Who is accountable for a run, and the `RiskTier` it was started at.
2. `RunGovernance(String owner, RiskTier tier)`
3. [RunBoard](RunBoard.md), [RunController](../../admin/RunController.md), [RunCoordinator](RunCoordinator.md), [RunPass](../../adapter/graph/RunPass.md) and [ScreenOverrideController](../../admin/ScreenOverrideController.md).
