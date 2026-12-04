# Producer

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/Producer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/Producer.java).

## The type

Who put an object on a run's blackboard: an agent, a named source such as the memory context an answer was copied from, or a human.

Public surface:

- `Producer(Kind kind, String name)`
- `static Producer agent(String agentId)`
- `static Producer source(String name)`
- `static Producer human()`
- `String toString()`

Nested enum `Producer.Kind`:

- `AGENT`
- `SOURCE`
- `HUMAN`

## Training

1. What is `Producer` responsible for?
2. Which methods does `Producer` expose?
3. What does the test `aSourceIsNamedAndTrimmed` cover?

### Answers

1. Who put an object on a run's blackboard: an agent, a named source such as the memory context an answer was copied from, or a human.
2. `agent`, `source`, `human`, `toString`.
3. `aSourceIsNamedAndTrimmed` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/ProducerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/ProducerTest.java) is the first test of `Producer`. It exercises the behavior named by that method: a source is named and trimmed. Other tests in that file: `aProducerNeedsAName`, `aHumanCarriesNoIdentifier`.
