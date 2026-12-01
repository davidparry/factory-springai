# BoardWriter

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/BoardWriter.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/BoardWriter.java).

## The type

Writes a step's verified output to every slice its spec writes and, during a step, the attempt's success record to the attempts slice, in one append at the head read before the model was called. A board that moved since that read refuses the whole append.

Package-private and protected members:

- `void write(Object output, WorkId work, long head, AttemptContext attempt)`: A step's record of success lands in the same append as its output, or neither lands.

## Training

1. What is `BoardWriter` responsible for?
2. Which package-private or protected methods does `BoardWriter` declare?
3. What does the test `aSucceededAttemptIsRecordedInTheSameAppendAsTheOutput` cover?

### Answers

1. Writes a step's verified output to every slice its spec writes and, during a step, the attempt's success record to the attempts slice, in one append at the head read before the model was called.
2. `write`.
3. `aSucceededAttemptIsRecordedInTheSameAppendAsTheOutput` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ChatClientAgentAttemptTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ChatClientAgentAttemptTest.java): `BoardWriter` records a succeeded attempt on the attempts slice right after the output, with its step, tokens, model calls and the output's own payload.
