# ObservedMemoryStorePostProcessor

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/ObservedMemoryStorePostProcessor.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/ObservedMemoryStorePostProcessor.java).

## The type

Wraps every `MemoryStore` bean in an `ObservedMemoryStore`, whichever module declared it, so no backend can leave the listeners out. A module declares its store with the return type `MemoryStore`, since the bean it gets back is the wrapper.

Public surface:

- `ObservedMemoryStorePostProcessor(ObjectProvider<MemoryListener> listeners)`
- `Object postProcessAfterInitialization(Object bean, String beanName)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ObservedMemoryStorePostProcessor implements `BeanPostProcessor`.

## Training

1. What is `ObservedMemoryStorePostProcessor` responsible for?
2. Which methods does `ObservedMemoryStorePostProcessor` expose?
3. What does the test `aModulesStoreIsWrappedSoListenersHearItsWrites` cover?

### Answers

1. Wraps every `MemoryStore` bean in an `ObservedMemoryStore`, whichever module declared it, so no backend can leave the listeners out.
2. `postProcessAfterInitialization`.
3. `aModulesStoreIsWrappedSoListenersHearItsWrites` in [factory-core/src/test/java/com/davidparry/factory/adapter/memory/ObservedMemoryStorePostProcessorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/memory/ObservedMemoryStorePostProcessorTest.java) is the first test of `ObservedMemoryStorePostProcessor`. It exercises the behavior named by that method: a modules store is wrapped so listeners hear its writes. Other tests in that file: `anAlreadyObservedStoreAndOtherBeansAreLeftAlone`.
