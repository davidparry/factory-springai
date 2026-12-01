# MemoryInbox

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/MemoryInbox.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/MemoryInbox.java).

## The type

Keeps notices in this process, links included, for the local profile and the tests. Every `memory` inbox writes to the one `Deliveries` the application holds.

Public surface:

- `String name()`
- `String type()`
- `boolean hears(String event)`
- `Attempt send(HumanNotice notice, String delivery)`

Nested record `MemoryInbox.Delivered`: One notice as a memory inbox kept it.

- `Delivered(String inbox, HumanNotice notice)`

Nested class `MemoryInbox.Deliveries`: What every memory inbox in this process has kept, oldest first.

- `void add(Delivered delivered)`
- `List<Delivered> all()`
- `Optional<String> link(WorkId work)`: The newest link sent for `work`.
- `void clear()`

## Training

1. What is `MemoryInbox` responsible for?
2. Which methods does `MemoryInbox` expose?
3. Which project types use `MemoryInbox`?

### Answers

1. Keeps notices in this process, links included, for the local profile and the tests.
2. `name`, `type`, `hears`, `send`.
3. [HitlConfig](../../config/HitlConfig.md) and [Inboxes](Inboxes.md).
