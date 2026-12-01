# ModelProvider

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelProvider.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelProvider.java).

## The type

The model providers an agent can run on: OpenAI, Anthropic and Ollama, whose support core brings, and ModelJars, whose support is in the `modeljars` module. A provider whose support is in a module of its own names that module, so a build without it says how to package it.

Public surface:

- `OPENAI(null)`: Also covers any OpenAI-compatible endpoint reached through `spring.ai.openai.base-url`.
- `ANTHROPIC(null)`: Claude, through the Anthropic API.
- `OLLAMA(null)`: A locally hosted model served by Ollama.
- `MODELJARS("modeljars")`: A model run inside this JVM by ModelJars, named by the Maven coordinate of its marker JAR.
- `Optional<String> module()`: The module that brings this provider's support, the one `-Dwith-<name>` packages; empty when core does.

## Training

1. What is `ModelProvider` responsible for?
2. Which methods does `ModelProvider` expose?
3. Which project types use `ModelProvider`?

### Answers

1. The model providers an agent can run on: OpenAI, Anthropic and Ollama, whose support core brings, and ModelJars, whose support is in the `modeljars` module.
2. `module`.
3. [AnthropicLimitsSource](AnthropicLimitsSource.md), [AnthropicSupport](AnthropicSupport.md), [ChatModelConfig](../../config/ChatModelConfig.md), [ChatModelRegistry](ChatModelRegistry.md), [GuardedChatClientFactory](GuardedChatClientFactory.md), [ModelHealth](ModelHealth.md), [ModelJarsLimitsSource](../modeljars/ModelJarsLimitsSource.md), [ModelJarsSupport](../modeljars/ModelJarsSupport.md) and 10 more.
