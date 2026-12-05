package com.davidparry.factory.adapter.improvement;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import static org.assertj.core.api.Assertions.assertThat;

/** The replay keeps each message, tool call and finish reason as text. */
class ReplayTextsTest {

    private static final AssistantMessage.ToolCall CALL = new AssistantMessage.ToolCall("1", "function", "boardGet",
            "{\"sequence\":1}");

    @Test
    void noPromptOrReplyIsNoText() {
        assertThat(ReplayTexts.prompt(null)).isEmpty();
        assertThat(ReplayTexts.response(null)).isEmpty();
        assertThat(ReplayTexts.response(new ChatResponse(List.of()))).isEmpty();
    }

    @Test
    void aPromptKeepsEachMessageAndTheToolCallsItCarries() {
        AssistantMessage call = AssistantMessage.builder().content("checking").toolCalls(List.of(CALL)).build();
        ToolResponseMessage result = ToolResponseMessage.builder()
                .responses(List.of(new ToolResponseMessage.ToolResponse("1", "boardGet", "REQ-001")))
                .build();

        assertThat(ReplayTexts.prompt(new Prompt(List.of(new UserMessage("the requirements"), call, result))))
                .contains("the requirements\n")
                .contains("checking\ntool-call boardGet {\"sequence\":1}\n");
    }

    @Test
    void aReplyKeepsItsTextToolCallsAndFinishReason() {
        AssistantMessage reply = AssistantMessage.builder().content("checking").toolCalls(List.of(CALL)).build();
        ChatResponse response = new ChatResponse(List.of(new Generation(reply,
                ChatGenerationMetadata.builder().finishReason("TOOL_CALLS").build())));

        assertThat(ReplayTexts.response(response))
                .isEqualTo("checking\ntool-call boardGet {\"sequence\":1}\nfinish: TOOL_CALLS\n");
        assertThat(ReplayTexts.response(new ChatResponse(List.of(new Generation(
                AssistantMessage.builder().content("ready").build()))))).isEqualTo("ready\n");
    }

    @Test
    void aMessageWithNoPartsHasNoTextAndAGenerationWithoutAMessageKeepsItsFinish() {
        AssistantMessage empty = AssistantMessage.builder().build();

        assertThat(ReplayTexts.prompt(new Prompt(List.of(empty)))).isEqualTo(MessageType.ASSISTANT + "\n\n");
        assertThat(ReplayTexts.response(new ChatResponse(List.of(new Generation(empty))))).isEmpty();
        assertThat(ReplayTexts.response(new ChatResponse(List.of(new Generation(null,
                ChatGenerationMetadata.builder().finishReason("STOP").build()))))).isEqualTo("finish: STOP\n");
    }
}
