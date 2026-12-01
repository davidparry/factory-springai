# MappingToolBinder

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/MappingToolBinder.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/MappingToolBinder.java).

## The type

Resolves tool ids to the objects of the `NamedTool` beans the rest of the application contributes.

Annotations: `@Component`.

Public surface:

- `MappingToolBinder(List<NamedTool> tools)`
- `List<Object> bind(List<ToolId> requested)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MappingToolBinder uses `Component` in this file.

## Training

1. What is `MappingToolBinder` responsible for?
2. Which methods does `MappingToolBinder` expose?
3. What does the test `resolvesRequestedToolsInSpecOrder` cover?

### Answers

1. Resolves tool ids to the objects of the `NamedTool` beans the rest of the application contributes.
2. `bind`.
3. `resolvesRequestedToolsInSpecOrder` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/MappingToolBinderTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/MappingToolBinderTest.java) is the first test of `MappingToolBinder`. It exercises the behavior named by that method: resolves requested tools in spec order. Other tests in that file: `anEmptyRequestBindsNothing`, `unknownToolsFailAtCompositionTime`, `duplicateBindingsFailAtConstruction`.
