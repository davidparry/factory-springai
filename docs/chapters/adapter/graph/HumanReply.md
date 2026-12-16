# HumanReply

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/HumanReply.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/HumanReply.java).

## The type

What a person did about the wait a run is interrupted at, read from its board: answered the readiness questions, decided the newest request, or let that request expire. The run resumes with it at the interrupt node it waits at, and that node's edges then route from the board, as every edge does. Its checkpoint keeps it as the node's output.

Public surface:

- `HumanReply(Kind kind, String request, String outcome, long sequence)`

## Training

1. What is `HumanReply` responsible for?
2. How is a `HumanReply` constructed?
3. Which project types use `HumanReply`?

### Answers

1. What a person did about the wait a run is interrupted at, read from its board: answered the readiness questions, decided the newest request, or let that request expire.
2. `HumanReply(Kind kind, String request, String outcome, long sequence)`
3. [FactoryGraph](FactoryGraph.md), [GraphRunDriver](GraphRunDriver.md) and [RunPass](RunPass.md).
