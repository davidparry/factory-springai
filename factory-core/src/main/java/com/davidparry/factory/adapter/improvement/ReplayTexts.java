package com.davidparry.factory.adapter.improvement;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * Renders a prompt and a reply as text for the replay. The text is stored, not logged.
 */
public final class ReplayTexts {

    private ReplayTexts() {
    }

    public static String prompt(Prompt prompt) {
        if (prompt == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (Message message : prompt.getInstructions()) {
            out.append(message.getMessageType()).append('\n');
            if (message.getText() != null) {
                out.append(message.getText()).append('\n');
            }
            if (message instanceof AssistantMessage assistant) {
                toolCalls(out, assistant);
            }
            out.append('\n');
        }
        return out.toString();
    }

    public static String response(ChatResponse response) {
        if (response == null || response.getResult() == null) {
            return "";
        }
        Generation generation = response.getResult();
        StringBuilder out = new StringBuilder();
        AssistantMessage output = generation.getOutput();
        if (output != null) {
            if (output.getText() != null) {
                out.append(output.getText()).append('\n');
            }
            toolCalls(out, output);
        }
        if (generation.getMetadata().getFinishReason() != null) {
            out.append("finish: ").append(generation.getMetadata().getFinishReason()).append('\n');
        }
        return out.toString();
    }

    private static void toolCalls(StringBuilder out, AssistantMessage message) {
        for (AssistantMessage.ToolCall call : message.getToolCalls()) {
            out.append("tool-call ").append(call.name()).append(' ').append(call.arguments()).append('\n');
        }
    }
}
