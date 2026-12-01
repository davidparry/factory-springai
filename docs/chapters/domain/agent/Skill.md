# Skill

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/Skill.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/Skill.java).

## The type

A titled block of instructions from a pack's `skills/` folder, appended to the agent's system prompt under `## Skill: <title>`.

Public surface:

- `Skill(SkillId id, String title, String body)`

## Training

1. What is `Skill` responsible for?
2. How is a `Skill` constructed?
3. What does the test `agentIdsAreTrimmedValueObjects` cover?

### Answers

1. A titled block of instructions from a pack's `skills/` folder, appended to the agent's system prompt under `## Skill: <title>`.
2. `Skill(SkillId id, String title, String body)`
3. `agentIdsAreTrimmedValueObjects` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java): An `AgentId` is trimmed and equals the constant it spells; `AgentId`, `SkillId` and `ToolId` refuse a blank value, and a `Skill` refuses a blank title or body.
