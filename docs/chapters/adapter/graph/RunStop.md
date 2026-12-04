# RunStop

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/RunStop.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/RunStop.java).

## The type

Ends a pass on the graph in a final status. A node, an interceptor or a hook throws it, the run fails with it, and `GraphRunDriver` records the stop it carries. It is how a run stops, not a fault, so it has no stack trace.

Package-private and protected members:

- `HumanGate.Stop stop()`

## Training

1. What is `RunStop` responsible for?
2. Which package-private or protected methods does `RunStop` declare?
3. Which project types use `RunStop`?

### Answers

1. Ends a pass on the graph in a final status.
2. `stop`.
3. [GraphRunDriver](GraphRunDriver.md), [PassInterceptors](PassInterceptors.md), [RunPass](RunPass.md) and [ScreenHook](ScreenHook.md).
