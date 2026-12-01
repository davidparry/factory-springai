# Thinking

Package `com.davidparry.factory.domain.model`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/model/Thinking.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/model/Thinking.java).

## The type

How a model reasons before it answers. Reasoning tokens count against the call's output limit, so this decides how much of `max-tokens` is left for the answer itself.

Public surface:

- `NONE`: Answers directly.
- `OPTIONAL`: Thinks only when the request asks it to, as Ollama's `think` flag controls.
- `ADAPTIVE`: Decides per request how much to think and cannot be switched off; the effort setting steers it.
- `ALWAYS`: Always reasons before answering.

## Training

1. What is `Thinking` responsible for?
2. Which values does `Thinking` have?
3. Which project types use `Thinking`?

### Answers

1. How a model reasons before it answers.
2. `NONE`, `OPTIONAL`, `ADAPTIVE`, `ALWAYS`.
3. [GuardedChatClientFactory](../../adapter/llm/GuardedChatClientFactory.md), [ModelLimitsVerifier](../../adapter/llm/ModelLimitsVerifier.md), [ModelProfile](ModelProfile.md), [ModelProfileOverride](../../adapter/llm/ModelProfileOverride.md) and [OpenAiSupport](../../adapter/llm/OpenAiSupport.md).
