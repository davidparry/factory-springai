# ModelFailover

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ModelFailover.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ModelFailover.java).

## The type

Moves one call between an agent's models. They are tried in the `ModelRouter`'s order, which its category's strategy sets from what the task would take on each, and a call moves to the next one only when its model is down, rate-limited, refusing the key, missing, disabled, or out of budget, or when a delivery judge still fails evidence validation on its retry. Each model gets a prompt planned for its own window and keeps the whole tool loop; replaying a half-finished loop is safe for the board and memory tools, which only read, but an MCP tool may run again.

Package-private and protected members:

- `String SERVED = "served"`
- `List<ModelCandidate> order(String taskInput)`: The agent's models in the order the router would try them now for `taskInput`.
- `Answer<O> answer(String taskInput, AgentSession session, long head, Consumer<O> evidenceCheck)`: The answer to `taskInput`, from a call whose memory is read from the board at `head`.

## Training

1. What is `ModelFailover` responsible for?
2. Which package-private or protected methods does `ModelFailover` declare?
3. What does the test `anOverloadedModelHandsTheCallToTheNextWithAPromptPlannedForItsWindow` cover?

### Answers

1. Moves one call between an agent's models.
2. `order`, `answer`.
3. `anOverloadedModelHandsTheCallToTheNextWithAPromptPlannedForItsWindow` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentFallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentFallbackTest.java): When the primary model is overloaded, `ModelFailover` hands the call to the next model with a prompt planned for its smaller window, and the attempt records how each model fared.
