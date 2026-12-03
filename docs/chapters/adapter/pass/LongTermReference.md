# LongTermReference

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/LongTermReference.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/LongTermReference.java).

## The type

What a pack's `long-term` block asks of long-term memory: the topic the prompt names it by, the least confidence and importance a proposition needs to be read, how many of the most important go in the prompt up front, and whether the model may search memory for more.

Public surface:

- `LongTermReference(String topic, Double minConfidence, Double minImportance, Integer eager, Boolean searchTool)`

## Training

1. What is `LongTermReference` responsible for?
2. How is a `LongTermReference` constructed?
3. What does the test `aBlockThatNamesOnlyItsTopicGetsTheDefaults` cover?

### Answers

1. What a pack's `long-term` block asks of long-term memory: the topic the prompt names it by, the least confidence and importance a proposition needs to be read, how many of the most important go in the prompt up front, and whether the model may search memory for more.
2. `LongTermReference(String topic, Double minConfidence, Double minImportance, Integer eager, Boolean searchTool)`
3. `aBlockThatNamesOnlyItsTopicGetsTheDefaults` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/LongTermReferenceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/LongTermReferenceTest.java) is the first test of `LongTermReference`. It exercises the behavior named by that method: a block that names only its topic gets the defaults. Other tests in that file: `aBlockKeepsWhatItSets`, `aBlockNeedsATopicAndLimitsInRange`.
