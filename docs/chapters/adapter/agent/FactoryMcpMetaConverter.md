# FactoryMcpMetaConverter

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/FactoryMcpMetaConverter.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/FactoryMcpMetaConverter.java).

## The type

The only converter MCP callbacks use: `params._meta` gets the running agent and the call's id, and nothing else, so a work id, a requirement or a board slice stays on the tool context.

Public surface:

- `String AGENT = "factory.agent"`
- `String CALL = "factory.call"`
- `Map<String, Object> convert(ToolContext toolContext)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `FactoryMcpMetaConverter.convert` uses `ToolContext`.
- **Spring AI `ToolContextToMcpMetaConverter`.** Copies selected tool-context values into an MCP call's params._meta. This factory's converter is the only one, and it copies the agent id and the call's id alone. FactoryMcpMetaConverter implements `ToolContextToMcpMetaConverter`.

## Training

1. What is `FactoryMcpMetaConverter` responsible for?
2. Which methods does `FactoryMcpMetaConverter` expose?
3. What does the test `metaCarriesOnlyTheAgentAndTheCall` cover?

### Answers

1. The only converter MCP callbacks use: `params._meta` gets the running agent and the call's id, and nothing else, so a work id, a requirement or a board slice stays on the tool context.
2. `convert`.
3. `metaCarriesOnlyTheAgentAndTheCall` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/FactoryMcpMetaConverterTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/FactoryMcpMetaConverterTest.java) is the first test of `FactoryMcpMetaConverter`. It exercises the behavior named by that method: meta carries only the agent and the call. Other tests in that file: `aMissingCallIdIsMintedAndTheWorkIdStaysOut`, `aMissingAgentFailsBeforeTheCallIsSent`, `anAgentOtherThanTheOneRunningTheStepFails`, `aBlankAgentOrACallWithNoRunningAgentFails`.
