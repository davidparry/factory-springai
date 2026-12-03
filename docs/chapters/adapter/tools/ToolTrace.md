# ToolTrace

Package `com.davidparry.factory.adapter.tools`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/tools/ToolTrace.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/tools/ToolTrace.java).

## The type

Hears each tool call a step's model makes: the arguments, what the tool returned, and what the model was shown after the result cap. The text is for the replay, never the log.

Annotations: `@FunctionalInterface`.

Public surface:

- `void called(String agent, String tool, String input, String raw, String shown)`: `agent` is the step's agent id, or `null` when the call carried none.
- `static ToolTrace none()`: A trace that keeps nothing.

Implemented by [ReplayRecorder](../improvement/ReplayRecorder.md).

## Training

1. What is `ToolTrace` responsible for?
2. Which methods does `ToolTrace` expose?
3. Which classes implement `ToolTrace`?

### Answers

1. Hears each tool call a step's model makes: the arguments, what the tool returned, and what the model was shown after the result cap.
2. `called`, `none`.
3. `ReplayRecorder`.
