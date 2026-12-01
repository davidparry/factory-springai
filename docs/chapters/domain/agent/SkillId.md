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
3. What does the test `agentIdsAreTrimmedValueObjects` cover?

### Answers

1. The name of a skill: its file name in the pack's `skills/` folder without `.md`, as the pack lists it under `skills:`.
2. `toString`.
3. `agentIdsAreTrimmedValueObjects` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java): An `AgentId` is trimmed and equals the constant it spells; `AgentId`, `SkillId` and `ToolId` refuse a blank value, and a `Skill` refuses a blank title or body.
