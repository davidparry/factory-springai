# ReplayTexts

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ReplayTexts.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ReplayTexts.java).

## The type

Renders a prompt and a reply as text for the replay. The text is stored, not logged.

Public surface:

- `static String prompt(Prompt prompt)`
- `static String response(ChatResponse response)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI prompt messages.** Message, AssistantMessage, ToolResponseMessage, Prompt, and MessageType are the pieces of a prompt. The token estimator measures them, including earlier tool calls and tool results, and AnthropicSupport gives every message type the same prompt-cache lifetime. `ReplayTexts.prompt` uses `Prompt`.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. `ReplayTexts.response` uses `ChatResponse`.
- **Spring AI `Generation`.** One generation inside a ChatResponse. The factory reads the assistant text and the finish reason from it. ReplayTexts uses `Generation` in this file.

## Training

1. What is `ReplayTexts` responsible for?
2. Which methods does `ReplayTexts` expose?
3. What does the test `noPromptOrReplyIsNoText` cover?

### Answers

1. Renders a prompt and a reply as text for the replay.
2. `prompt`, `response`.
3. `noPromptOrReplyIsNoText` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ReplayTextsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ReplayTextsTest.java) is the first test of `ReplayTexts`. It exercises the behavior named by that method: no prompt or reply is no text. Other tests in that file: `aPromptKeepsEachMessageAndTheToolCallsItCarries`, `aReplyKeepsItsTextToolCallsAndFinishReason`, `aMessageWithNoPartsHasNoTextAndAGenerationWithoutAMessageKeepsItsFinish`.
