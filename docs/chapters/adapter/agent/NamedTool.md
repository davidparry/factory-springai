# NamedTool

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/NamedTool.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/NamedTool.java).

## The type

One tool the application can attach to an agent: a domain id and an object whose `@Tool` methods the model may call. The agent factory turns those methods into callbacks with Spring AI's `ToolCallbacks.from`, so `callback` cannot be a `ToolCallback` or a `ToolCallbackProvider`, and its tool names must not clash with another bound tool's.

Public surface:

- `NamedTool(ToolId id, Object callback)`

## Training

1. What is `NamedTool` responsible for?
2. How is a `NamedTool` constructed?
3. Which project types use `NamedTool`?

### Answers

1. One tool the application can attach to an agent: a domain id and an object whose `@Tool` methods the model may call.
2. `NamedTool(ToolId id, Object callback)`
3. [AgentConfig](../../config/AgentConfig.md) and [MappingToolBinder](MappingToolBinder.md).
