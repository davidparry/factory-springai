# CallGuardAdvisor

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CallGuardAdvisor.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CallGuardAdvisor.java).

## The type

Guards every request the model receives, not just the first: it sits inside the tool-call loop and inside schema repairs, so tool results and repair notes that pile up are budgeted too.

Public surface:

- `int ORDER = Ordered.LOWEST_PRECEDENCE - 1000`: Inside the tool loop and the schema repairs, outside the model call itself.
- `CallGuardAdvisor(ProviderSupport provider)`
- `ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain)`
- `String getName()`
- `int getOrder()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatClientAttributes`.** Request attributes an advisor can read. CallGuardAdvisor reads Spring AI's own: whether the provider's structured output is on, and otherwise the format instructions it counts as part of the prompt. CallGuardAdvisor uses `ChatClientAttributes` in this file.
- **Spring AI `ChatClientRequest` and `ChatClientResponse`.** The objects an advisor sees for one call: the outgoing prompt and the incoming reply. `CallGuardAdvisor.adviseCall` uses `ChatClientRequest`.
- **Spring AI `CallAdvisor` and `CallAdvisorChain`.** A hook around one model call. adviseCall sees the request, calls chain.nextCall to continue, then sees the response. The chain is not a functional interface, so a test supplies an object. CallGuardAdvisor implements `CallAdvisor`.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. CallGuardAdvisor uses `ChatResponse` in this file.
- **Spring AI `ToolCallingChatOptions`.** Chat options that also carry the tool list. The token estimator counts those tool schemas before the call is sent. CallGuardAdvisor uses `ToolCallingChatOptions` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. CallGuardAdvisor uses `Ordered` in this file.

## Training

1. What is `CallGuardAdvisor` responsible for?
2. Which methods does `CallGuardAdvisor` expose?
3. What does the test `aTracedReplyWithoutToolCallsGoesThrough` cover?

### Answers

1. Guards every request the model receives, not just the first: it sits inside the tool-call loop and inside schema repairs, so tool results and repair notes that pile up are budgeted too.
2. `adviseCall`, `getName`, `getOrder`.
3. `aTracedReplyWithoutToolCallsGoesThrough` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CallGuardAdvisorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CallGuardAdvisorTest.java) is the first test of `CallGuardAdvisor`. It exercises the behavior named by that method: a traced reply without tool calls goes through. Other tests in that file: `anUnknownToolIsRefusedWhenCallbacksAreMissingOrEmpty`.
