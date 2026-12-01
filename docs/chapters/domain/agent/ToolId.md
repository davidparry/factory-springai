# ToolId

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ToolId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ToolId.java).

## The type

Name of a tool an agent is allowed to call.

Public surface:

- `ToolId(String value)`
- `String toString()`

## Training

1. What is `ToolId` responsible for?
2. Which methods does `ToolId` expose?
3. What does the test `agentIdsAreTrimmedValueObjects` cover?

### Answers

1. Name of a tool an agent is allowed to call.
2. `toString`.
3. `agentIdsAreTrimmedValueObjects` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java): An `AgentId` is trimmed and equals the constant it spells; `AgentId`, `SkillId` and `ToolId` refuse a blank value, and a `Skill` refuses a blank title or body.
