# KillSwitch

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/KillSwitch.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/KillSwitch.java).

## The type

Stops passes in this process. Configuration sets it when the process starts. Engaging or releasing it lasts until the process stops; a restart returns to the configured value. A pass already inside a model call finishes that call, and the next step does not start.

Public surface:

- `KillSwitch(boolean engaged)`
- `boolean engaged()`: Whether a pass should stop before its next step.
- `void engage()`: Stops the next step of every pass in this process.
- `void release()`: Lets passes run again in this process.

## Training

1. What is `KillSwitch` responsible for?
2. Which methods does `KillSwitch` expose?
3. Which project types use `KillSwitch`?

### Answers

1. Stops passes in this process.
2. `engaged`, `engage`, `release`.
3. [GovernanceController](../../admin/GovernanceController.md), [GraphRunDriver](../../adapter/graph/GraphRunDriver.md), [RunConfig](../../config/RunConfig.md) and [RunCoordinator](RunCoordinator.md).
