# RunLocks

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunLocks.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunLocks.java).

## The type

Serialises what this node does to one run: starting it, answering it, deciding its request and resuming it. A fixed set of stripes keeps the locks bounded; two works that share a stripe only wait for each other. Across nodes, the snapshot store's versioned save refuses the second writer.

Public surface:

- `RunLocks()`
- `<T> T locked(WorkId run, Supplier<T> work)`: What `work` returns, with this node's other changes to `run` held off.

## Training

1. What is `RunLocks` responsible for?
2. Which methods does `RunLocks` expose?
3. Which project types use `RunLocks`?

### Answers

1. Serialises what this node does to one run: starting it, answering it, deciding its request and resuming it.
2. `locked`.
3. [EmbabelRuns](EmbabelRuns.md), [HitlConfig](../../config/HitlConfig.md), [HumanDesk](HumanDesk.md) and [RunConfig](../../config/RunConfig.md).
