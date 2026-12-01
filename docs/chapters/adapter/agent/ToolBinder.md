# ToolBinder

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ToolBinder.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ToolBinder.java).

## The type

Resolves the tool ids an agent's pack lists to the objects whose `@Tool` methods that agent may call. The agent factory turns those methods into Spring AI callbacks.

Public surface:

- `List<Object> bind(List<ToolId> requested)`: The tool object for each id in `requested`, in the same order.

Implemented by [MappingToolBinder](MappingToolBinder.md).

## Training

1. What is `ToolBinder` responsible for?
2. Which methods does `ToolBinder` expose?
3. Which classes implement `ToolBinder`?

### Answers

1. Resolves the tool ids an agent's pack lists to the objects whose `@Tool` methods that agent may call.
2. `bind`.
3. `MappingToolBinder`.
