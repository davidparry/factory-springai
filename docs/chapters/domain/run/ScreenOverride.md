# ScreenOverride

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenOverride.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenOverride.java).

## The type

Lets a named reviewer overrule the texts on one work that the `PromptScreen` still refuses, records who did on the work's board as a `ScreenAllowance`, then runs one pass. The reviewer's name comes from the caller: the admin API passes the person its token names. The allowance lives in this process, as the screen's verdict cache does. A run escalated by the screen continues when those texts are allowed. Any other final status stays as it was recorded. Rewriting or deleting a memory context is what stops a stored answer from reaching a later run.

Public surface:

- `ScreenOverride(MemoryStore memory, MemoryCodec codec, PromptScreen screen, RunDriver runs, Clock clock)`
- `RunResult allow(WorkId work, String reviewer)`: Allows every requirements text, person-written answer and decision note on `work` that the screen still refuses, records that `reviewer` did, then runs one pass.

## Training

1. What is `ScreenOverride` responsible for?
2. Which methods does `ScreenOverride` expose?
3. Which project types use `ScreenOverride`?

### Answers

1. Lets a named reviewer overrule the texts on one work that the `PromptScreen` still refuses, records who did on the work's board as a `ScreenAllowance`, then runs one pass.
2. `allow`.
3. [RunConfig](../../config/RunConfig.md) and [ScreenOverrideController](../../admin/ScreenOverrideController.md).
