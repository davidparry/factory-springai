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
3. What does the test `aToolNeedsAnId` cover?

### Answers

1. Name of a tool an agent is allowed to call.
2. `toString`.
3. `aToolNeedsAnId` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ToolIdTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ToolIdTest.java) is the first test of `ToolId`. It exercises the behavior named by that method: a tool needs an id.
