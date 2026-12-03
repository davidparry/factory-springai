# ToolCalls

Package `com.davidparry.factory.adapter.tools`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/tools/ToolCalls.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/tools/ToolCalls.java).

## The type

How many times each tool ran during one try of a step. A tool past its cap stops the try, and once the model has answered, a pack tool that ran fewer times than its pack requires fails the try.

Public surface:

- `ToolCalls(int cap)`
- `int count(String tool)`: How many times `tool` ran.
- `Optional<StepFailure> shortfall(Map<String, Integer> minimums)`: The tool-minimum failure when a tool in `minimums` ran fewer times than it requires.

## Training

1. What is `ToolCalls` responsible for?
2. Which methods does `ToolCalls` expose?
3. Which project types use `ToolCalls`?

### Answers

1. How many times each tool ran during one try of a step.
2. `count`, `shortfall`.
3. [CountedTool](CountedTool.md) and [FactoryTools](FactoryTools.md).
