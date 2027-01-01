# BoardWriter

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/BoardWriter.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/BoardWriter.java).

## The type

Writes a step's verified output to every slice its spec writes and, during a step, the attempt's success record to the attempts slice and the manifest of its memory pack to the memory-packs slice, in one append at the head read before the model was called. A board that moved since that read refuses the whole append.

Package-private and protected members:

- `void write(Object output, WorkId work, long head, AttemptContext attempt)`: A step's record of success lands in the same append as its output, or neither lands.
- `void write(Object output, WorkId work, long head, AttemptContext attempt, List<NewEntry> records)`: The same write, with `records` ahead of the output in the same append.

## Training

1. What is `BoardWriter` responsible for?
2. Which package-private or protected methods does `BoardWriter` declare?
3. What does the test `anEmptyWriteAndAComputedAgentBothLand` cover?

### Answers

1. Writes a step's verified output to every slice its spec writes and, during a step, the attempt's success record to the attempts slice and the manifest of its memory pack to the memory-packs slice, in one append at the head read before the model was called.
2. `write`.
3. `anEmptyWriteAndAComputedAgentBothLand` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/BoardWriterTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/BoardWriterTest.java) is the first test of `BoardWriter`. It exercises the behavior named by that method: an empty write and a computed agent both land.
