# CompactToolCallback

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CompactToolCallback.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CompactToolCallback.java).

## The type

The same spec tool with a smaller definition for the model: the spec server's input schemas carry a long description on every property, and together they are most of a small model's context before the requirements are even read. Property descriptions, schema boilerplate and defaults are dropped, and the tool's own description is cut to its first sentence. The call itself is the delegate's, untouched: the server still validates every argument. What is cut includes the server's advice on its own arguments, such as that `by: user` records a person's decision and is not for an agent's own judgment; `AutomaticToolCallback` takes `by` out of what an agent sees and sends `automatic` on every call it makes.

Public surface:

- `ToolDefinition getToolDefinition()`
- `ToolMetadata getToolMetadata()`
- `String call(String toolInput)`
- `String call(String toolInput, ToolContext toolContext)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `CompactToolCallback.call` uses `ToolContext`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. CompactToolCallback implements `ToolCallback`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. CompactToolCallback uses `JsonNode` in this file.

## Training

1. What is `CompactToolCallback` responsible for?
2. Which methods does `CompactToolCallback` expose?
3. What does the test `theSchemaLosesItsDescriptionsAndBoilerplate` cover?

### Answers

1. The same spec tool with a smaller definition for the model: the spec server's input schemas carry a long description on every property, and together they are most of a small model's context before the requirements are even read.
2. `getToolDefinition`, `getToolMetadata`, `call`.
3. `theSchemaLosesItsDescriptionsAndBoilerplate` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CompactToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CompactToolCallbackTest.java) is the first test of `CompactToolCallback`. It exercises the behavior named by that method: the schema loses its descriptions and boilerplate. Other tests in that file: `anArgumentOrADefinitionNamedLikeAKeywordIsKept`, `anUnparseableSchemaIsKeptAsItWas`, `theCallAndTheMetadataAreTheDelegates`, `aToolWithoutADescriptionIsDescribedByItsNameAndALongSentenceIsCut`, `aToolWithoutASchemaIsRefusedAsSpringAiRefusesOne`.
