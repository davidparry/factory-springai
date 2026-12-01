# ChatModelRegistry

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ChatModelRegistry.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ChatModelRegistry.java).

## The type

Looks up the `ChatModel` bean for a provider, among those the providers' starters configured. `GuardedChatClientFactory` builds each model's chat client on it.

Public surface:

- `ChatModelRegistry(Map<ModelProvider, ChatModel> models)`
- `ChatModel require(ModelProvider provider)`
- `Set<ModelProvider> available()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. The `ChatModelRegistry` constructor takes `ChatModel`.

## Training

1. What is `ChatModelRegistry` responsible for?
2. Which methods does `ChatModelRegistry` expose?
3. What does the test `returnsTheModelRegisteredForAProvider` cover?

### Answers

1. Looks up the `ChatModel` bean for a provider, among those the providers' starters configured.
2. `require`, `available`.
3. `returnsTheModelRegisteredForAProvider` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ChatModelRegistryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ChatModelRegistryTest.java) is the first test of `ChatModelRegistry`. It exercises the behavior named by that method: returns the model registered for a provider. Other tests in that file: `explainsWhichProvidersAreActuallyAvailable`, `reportsNoProvidersWhenNoneAreConfigured`.
