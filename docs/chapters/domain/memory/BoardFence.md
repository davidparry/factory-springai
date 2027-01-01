# BoardFence

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/BoardFence.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/BoardFence.java).

## The type

A pass's authority to write one work board. The token must still be on that board when the write's expected head is used. A takeover between the token read and mutation changes the same head, so the store's CAS refuses the mutation.

Public surface:

- `BoardFence(WorkId work, String token)`
- `MemoryId OWNER = MemoryId.PASS_LEASES`
- `String TYPE = "PassOwner"`
- `<T> T during(Supplier<T> action)`
- `static boolean active(WorkId work)`
- `static void check(MemoryStore memory, WorkId work)`
- `static List<MemoryEntry> append(MemoryStore memory, WorkId work, long head, Producer producer, List<NewEntry> entries)`
- `static MemoryEntry hide(MemoryStore memory, WorkId work, long head, long sequence)`
- `static MemoryStore writes(MemoryStore memory)`: Binds a pass's board writer without changing what callers outside the pass can write.

Nested class `BoardFence.Lost`:

- `Lost(WorkId work)`

## Training

1. What is `BoardFence` responsible for?
2. Which methods does `BoardFence` expose?
3. What does the test `aDifferentNestedFenceStillEnforcesTheOuterWorksOwner` cover?

### Answers

1. A pass's authority to write one work board.
2. `during`, `active`, `check`, `append`, `hide`, `writes`.
3. `aDifferentNestedFenceStillEnforcesTheOuterWorksOwner` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/BoardFenceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/BoardFenceTest.java) is the first test of `BoardFence`. It exercises the behavior named by that method: a different nested fence still enforces the outer works owner.
