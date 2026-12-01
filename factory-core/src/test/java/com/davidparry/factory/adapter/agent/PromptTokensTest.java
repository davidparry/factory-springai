package com.davidparry.factory.adapter.agent;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.support.ToolCallbacks;

import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.testsupport.LookupTool;

import static org.assertj.core.api.Assertions.assertThat;

class PromptTokensTest {

    private static final TokenEstimator ONE_PER_CHAR = text -> text == null ? 0 : text.length();

    @Test
    void countsEveryMessageWithItsTemplateOverhead() {
        Prompt prompt = new Prompt(List.of(new SystemMessage("sys"), new UserMessage("hello")));

        assertThat(PromptTokens.estimate(ONE_PER_CHAR, prompt, null)).isEqualTo(3 + 5 + 2 * PromptTokens.PER_MESSAGE);
    }

    @Test
    void countsToolCallsAndToolResultsFromEarlierTurns() {
        AssistantMessage call = AssistantMessage.builder()
                .content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall("1", "function", "lookup", "{\"id\":\"a\"}")))
                .build();
        ToolResponseMessage result = ToolResponseMessage.builder()
                .responses(List.of(new ToolResponseMessage.ToolResponse("1", "lookup", "missing:a")))
                .build();
        Prompt prompt = new Prompt(List.of(new UserMessage("u"), call, result));

        int estimate = PromptTokens.estimate(ONE_PER_CHAR, prompt, null);

        assertThat(estimate).isEqualTo(1 + ("lookup".length() + "{\"id\":\"a\"}".length())
                + ("lookup".length() + "missing:a".length()) + 3 * PromptTokens.PER_MESSAGE);
    }

    @Test
    void countsToolSchemasAndTheFormatInstructions() {
        ToolCallingChatOptions options = ToolCallingChatOptions.builder()
                .toolCallbacks(Arrays.asList(ToolCallbacks.from(new LookupTool())))
                .build();
        Prompt bare = new Prompt(List.of(new UserMessage("u")));
        Prompt withTools = new Prompt(List.of(new UserMessage("u")), options);

        int tools = PromptTokens.estimate(ONE_PER_CHAR, withTools, null) - PromptTokens.estimate(ONE_PER_CHAR, bare, null);

        assertThat(tools).isEqualTo(PromptTokens.tools(ONE_PER_CHAR, options.getToolCallbacks())).isGreaterThan(
                PromptTokens.PER_TOOL);
        assertThat(PromptTokens.estimate(ONE_PER_CHAR, bare, "format!")
                - PromptTokens.estimate(ONE_PER_CHAR, bare, null)).isEqualTo(7);
    }
}
