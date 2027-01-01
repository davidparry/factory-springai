# EmptyReplyAdvisor

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/EmptyReplyAdvisor.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/EmptyReplyAdvisor.java).

## The type

Fails a call whose final reply has no text, so an improvement agent that answers nothing fails its call rather than reading as a reply that is not JSON.

Public surface:

- `ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain)`
- `String getName()`
- `int getOrder()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatClientRequest` and `ChatClientResponse`.** The objects an advisor sees for one call: the outgoing prompt and the incoming reply. `EmptyReplyAdvisor.adviseCall` uses `ChatClientRequest`.
- **Spring AI `CallAdvisor` and `CallAdvisorChain`.** A hook around one model call. adviseCall sees the request, calls chain.nextCall to continue, then sees the response. The chain is not a functional interface, so a test supplies an object. EmptyReplyAdvisor implements `CallAdvisor`.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. EmptyReplyAdvisor uses `ChatResponse` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. EmptyReplyAdvisor uses `Ordered` in this file.

## Training

1. What is `EmptyReplyAdvisor` responsible for?
2. Which methods does `EmptyReplyAdvisor` expose?
3. What does the test `aReplyWithTextGoesThroughAsItCame` cover?

### Answers

1. Fails a call whose final reply has no text, so an improvement agent that answers nothing fails its call rather than reading as a reply that is not JSON.
2. `adviseCall`, `getName`, `getOrder`.
3. `aReplyWithTextGoesThroughAsItCame` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/EmptyReplyAdvisorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/EmptyReplyAdvisorTest.java) is the first test of `EmptyReplyAdvisor`. It exercises the behavior named by that method: a reply with text goes through as it came. Other tests in that file: `aCallWithNoReplyOrOnlyBlankTextFails`, `aProviderContextFinishIsDistinguishedFromAnEmptyReply`, `itRunsOutsideTheToolLoopUnderItsOwnName`.
