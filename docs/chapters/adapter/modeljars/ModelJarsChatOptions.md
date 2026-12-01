# ModelJarsChatOptions

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsChatOptions.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsChatOptions.java).

## The type

Spring AI's tool-calling options with the three modeljars reads from each request: `numCtx`, the window the model is opened with; `seed`, where its sampler starts; and `think`, which picks the chat template with or without the thinking block. Tools ride along, so a model ModelJars has not qualified for tool calling refuses them instead of answering without them.

Public surface:

- `static Builder builder()`
- `Integer getNumCtx()`: The window the model is opened with, in tokens; `null` when the request sets none.
- `Integer getSeed()`
- `Boolean getThink()`: Whether the reply may think before it answers; `null` keeps the template ModelJars opened the model on.
- `Builder mutate()`
- `boolean equals(Object other)`
- `int hashCode()`

Nested class `ModelJarsChatOptions.Builder`: Builds `ModelJarsChatOptions`; combined with another of its kind, it takes each value the other sets.

- `Builder numCtx(Integer numCtx)`
- `Builder seed(Integer seed)`
- `Builder think(Boolean think)`
- `Builder combineWith(ChatOptions.Builder<?> other)`
- `ModelJarsChatOptions build()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. ModelJarsChatOptions uses `ChatOptions` in this file.
- **Spring AI `DefaultToolCallingChatOptions`.** Spring AI's own ToolCallingChatOptions, with a builder that merges two option sets. ModelJarsChatOptions extends it with the window, seed and think switch the in-JVM models read. ModelJarsChatOptions extends `DefaultToolCallingChatOptions`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. ModelJarsChatOptions uses `ToolCallback` in this file.

## Training

1. What is `ModelJarsChatOptions` responsible for?
2. Which methods does `ModelJarsChatOptions` expose?
3. What does the test `aCopyKeepsEveryValueAndEqualsItsOriginal` cover?

### Answers

1. Spring AI's tool-calling options with the three modeljars reads from each request: `numCtx`, the window the model is opened with; `seed`, where its sampler starts; and `think`, which picks the chat template with or without the thinking block.
2. `builder`, `getNumCtx`, `getSeed`, `getThink`, `mutate`, `equals`, `hashCode`.
3. `aCopyKeepsEveryValueAndEqualsItsOriginal` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsChatOptionsTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsChatOptionsTest.java) is the first test of `ModelJarsChatOptions`. It exercises the behavior named by that method: a copy keeps every value and equals its original. Other tests in that file: `combiningTakesEachValueTheOtherSetsAndKeepsTheRest`, `optionsThatDifferInTheirWindowSeedOrThinkAreNotEqual`.
