# MemoryCodec

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryCodec.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryCodec.java).

## The type

Turns values into board payloads and back, and names the type each payload is stored under.

Public surface:

- `String typeOf(Class<?> type)`: The type name stored with every entry whose payload holds a `type`.
- `String encode(Object value)`: The payload that stores `value` on the board.
- `<T> T decode(MemoryEntry entry, Class<T> type)`: Reads `entry`'s payload back as a `type`; fails if it was not stored as one.
- `default NewEntry entry(MemoryId slice, Object value)`: An entry for `slice` that holds `value` under the name of its type.

Implemented by [JsonMemoryCodec](../../adapter/memory/JsonMemoryCodec.md).

## Training

1. What is `MemoryCodec` responsible for?
2. Which methods does `MemoryCodec` expose?
3. Which classes implement `MemoryCodec`?

### Answers

1. Turns values into board payloads and back, and names the type each payload is stored under.
2. `typeOf`, `encode`, `decode`, `entry`.
3. `JsonMemoryCodec`.
