# OutputGate

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/OutputGate.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/OutputGate.java).

## The type

What stands between an agent's guarded output and the board: it may ask the agent again, refuse the output, or adjust it. It writes nothing to the board before the agent's own write, which is made at the head read earlier, so what it has to record travels with that write.

Public surface:

- `OutputGate OPEN = new OutputGate() { }`: Lets every output through as it is.
- `default <O> Passed<O> pass(AgentSpec<?, O> spec, String task, AgentSession session, O output, Function<String, O> again)`

Nested record `OutputGate.Passed`: The output kept, and what is recorded with it.

- `Passed(O output, List<NewEntry> records)`

Implemented by [JudgeGate](../assurance/JudgeGate.md).

## Training

1. What is `OutputGate` responsible for?
2. Which methods does `OutputGate` expose?
3. Which classes implement `OutputGate`?

### Answers

1. What stands between an agent's guarded output and the board: it may ask the agent again, refuse the output, or adjust it.
2. `pass`.
3. `JudgeGate`.
