# DesignOutputs

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/DesignOutputs.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/DesignOutputs.java).

## The type

What the design guards read from the board: a step's newest successful output, and a draft's ids.

Package-private and protected members:

- `static <T> T newest(BoardView board, MemoryCodec codec, AgentId agent, Class<T> type)`: The output of `agent`'s newest successful attempt on `board`, or null if it has none.
- `static Set<String> cited(ComponentDraft draft)`: Every requirement id a component of `draft` cites.

## Training

1. What is `DesignOutputs` responsible for?
2. Which package-private or protected methods does `DesignOutputs` declare?
3. What does the test `anAnswerOfAnotherTypeFromTheSameAgentIsPassedOver` cover?

### Answers

1. What the design guards read from the board: a step's newest successful output, and a draft's ids.
2. `newest`, `cited`.
3. `anAnswerOfAnotherTypeFromTheSameAgentIsPassedOver` in [factory-core/src/test/java/com/davidparry/factory/domain/design/DesignOutputsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignOutputsTest.java) is the first test of `DesignOutputs`. It exercises the behavior named by that method: an answer of another type from the same agent is passed over. Other tests in that file: `theGuardsReadTheOptionCodeSelectedAfterTheDraft`.
