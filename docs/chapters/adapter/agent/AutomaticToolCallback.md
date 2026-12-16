# AutomaticToolCallback

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/AutomaticToolCallback.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/AutomaticToolCallback.java).

## The type

A spec tool as an agent is given it. The server's `by` field says who accepts what a call writes: `user` relays a person's approval of those exact words, and `automatic` lets the server's deterministic review decide. An agent is not a person, so `by` is taken out of the schema the model reads, and every call is made with `by: automatic`, whatever the model sent. A tool whose schema has no `by` is passed through as it is, and so is input that is not a JSON object, which the MCP client refuses before the server sees it.

Public surface:

- `ToolDefinition getToolDefinition()`
- `ToolMetadata getToolMetadata()`
- `String call(String toolInput)`
- `String call(String toolInput, ToolContext toolContext)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `AutomaticToolCallback.call` uses `ToolContext`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. AutomaticToolCallback implements `ToolCallback`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. AutomaticToolCallback uses `JsonNode` in this file.

## Training

1. What is `AutomaticToolCallback` responsible for?
2. Which methods does `AutomaticToolCallback` expose?
3. What does the test `theModelReadsNoByAndEveryCallIsAutomatic` cover?

### Answers

1. A spec tool as an agent is given it.
2. `getToolDefinition`, `getToolMetadata`, `call`.
3. `theModelReadsNoByAndEveryCallIsAutomatic` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/AutomaticToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/AutomaticToolCallbackTest.java) is the first test of `AutomaticToolCallback`. It exercises the behavior named by that method: the model reads no by and every call is automatic. Other tests in that file: `aByThatIsNotRequiredIsStillTakenOut`, `aToolWithoutByIsPassedThroughAsItIs`, `inputThatIsNotAnObjectIsLeftForTheClientToRefuse`, `theMetadataIsTheDelegates`.
