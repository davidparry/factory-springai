# ToolContractAdvisor

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ToolContractAdvisor.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ToolContractAdvisor.java).

## The type

After the tool loop, refuses a final reply whose pack tools ran fewer times than the contract requires. A reply that still asks for tools is left alone: the loop has not finished.

Public surface:

- `int ORDER = Ordered.HIGHEST_PRECEDENCE + 200`: Before `ToolCallingAdvisor`, so this after-step runs once the tool rounds return.
- `ToolContractAdvisor(ToolContract contract)`
- `ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain)`
- `String getName()`
- `int getOrder()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatClientRequest` and `ChatClientResponse`.** The objects an advisor sees for one call: the outgoing prompt and the incoming reply. `ToolContractAdvisor.adviseCall` uses `ChatClientRequest`.
- **Spring AI `CallAdvisor` and `CallAdvisorChain`.** A hook around one model call. adviseCall sees the request, calls chain.nextCall to continue, then sees the response. The chain is not a functional interface, so a test supplies an object. ToolContractAdvisor implements `CallAdvisor`.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. ToolContractAdvisor uses `ChatResponse` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ToolContractAdvisor uses `Ordered` in this file.

## Training

1. What is `ToolContractAdvisor` responsible for?
2. Which methods does `ToolContractAdvisor` expose?
3. What does the test `aMetLedgerReturnsTheResponse` cover?

### Answers

1. After the tool loop, refuses a final reply whose pack tools ran fewer times than the contract requires.
2. `adviseCall`, `getName`, `getOrder`.
3. `aMetLedgerReturnsTheResponse` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ToolContractAdvisorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ToolContractAdvisorTest.java) is the first test of `ToolContractAdvisor`. It exercises the behavior named by that method: a met ledger returns the response. Other tests in that file: `aShortLedgerFailsWithCountsAndNotTheUserText`, `aReplyThatStillHasToolCallsIsNotJudged`, `anEmptyContractDoesNotRequireALedger`, `aContractOfMaximumsAloneDoesNotJudgeTheReply`, `aMissingLedgerIsAWiringBug`, `aReplyWithoutAChatResponseIsJudgedOnTheLedger`, `aShortLedgerWithoutTheCallTraceIsAWiringBug`.
