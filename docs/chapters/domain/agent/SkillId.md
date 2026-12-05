# SkillId

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/SkillId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/SkillId.java).

## The type

The name of a skill: its file name in the pack's `skills/` folder without `.md`, as the pack lists it under `skills:`.

Public surface:

- `SkillId(String value)`
- `String toString()`

## Training

1. What is `SkillId` responsible for?
2. Which methods does `SkillId` expose?
3. What does the test `aSkillNeedsAnId` cover?

### Answers

1. The name of a skill: its file name in the pack's `skills/` folder without `.md`, as the pack lists it under `skills:`.
2. `toString`.
3. `aSkillNeedsAnId` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/SkillIdTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/SkillIdTest.java) is the first test of `SkillId`. It exercises the behavior named by that method: a skill needs an id.
