package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Estimates the tokens a request holds before it is sent: every message, including tool calls and
 * tool results from earlier turns, every tool schema, and the output format instructions that are
 * appended to the user message last.
 */
final class PromptTokens {

    /** Role markers and separators the chat template adds around each message. */
    static final int PER_MESSAGE = 4;

    /** Wrapping a provider adds around each tool definition. */
    static final int PER_TOOL = 12;

    private PromptTokens() {
    }

    static int estimate(TokenEstimator estimator, Prompt prompt, String outputFormat) {
        int total = 0;
        for (Message message : prompt.getInstructions()) {
            total += PER_MESSAGE + estimator.estimate(message.getText());
            if (message instanceof AssistantMessage assistant) {
                for (AssistantMessage.ToolCall call : assistant.getToolCalls()) {
                    total += estimator.estimate(call.name()) + estimator.estimate(call.arguments());
                }
            }
            if (message instanceof ToolResponseMessage results) {
                for (ToolResponseMessage.ToolResponse result : results.getResponses()) {
                    total += estimator.estimate(result.name()) + estimator.estimate(result.responseData());
                }
            }
        }
        if (prompt.getOptions() instanceof ToolCallingChatOptions options && options.getToolCallbacks() != null) {
            total += tools(estimator, options.getToolCallbacks());
        }
        if (outputFormat != null) {
            total += estimator.estimate(outputFormat);
        }
        return total;
    }

    static int tools(TokenEstimator estimator, List<ToolCallback> callbacks) {
        int total = 0;
        for (ToolCallback callback : callbacks) {
            total += schema(estimator, callback.getToolDefinition());
        }
        return total;
    }

    static int schema(TokenEstimator estimator, ToolDefinition definition) {
        return PER_TOOL + estimator.estimate(definition.name()) + estimator.estimate(definition.description())
                + estimator.estimate(definition.inputSchema());
    }
}
