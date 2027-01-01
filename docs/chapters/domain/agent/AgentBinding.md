# AgentBinding

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentBinding.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentBinding.java).

## The type

The Java half of an agent: typed I/O, how to turn input into task text, and the output guard.

Public surface:

- `AgentBinding(AgentId id, Class<I> inputType, Class<O> outputType, Function<I, String> userMessage, OutputGuard<O> guard, AgentOptions<I, O> options)`
- `AgentBinding(AgentId id, Class<I> inputType, Class<O> outputType, Function<I, String> userMessage, OutputGuard<O> guard)`
- `AgentBinding<I, O> with(AgentOptions<I, O> chosen)`: This binding with `chosen` handling its replies.
- `static <I, O> AgentBinding<I, O> of(AgentId id, Class<I> inputType, Class<O> outputType, Function<I, String> userMessage, OutputGuard<O> guard)`
- `static <I, O> AgentBinding<I, O> of(AgentId id, Class<I> inputType, Class<O> outputType, Function<I, String> userMessage)`: A binding whose guard keeps every output unchanged.

## Training

1. What is `AgentBinding` responsible for?
2. Which methods does `AgentBinding` expose?
3. What does the test `composeJoinsAPackToAJavaBinding` cover?

### Answers

1. The Java half of an agent: typed I/O, how to turn input into task text, and the output guard.
2. `with`, `of`.
3. `composeJoinsAPackToAJavaBinding` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java): `AgentSpec.compose` takes the model role from the `AgentPack` and the user message and guard from the `AgentBinding`; a pack without an `llm` block asks nothing of its model.
