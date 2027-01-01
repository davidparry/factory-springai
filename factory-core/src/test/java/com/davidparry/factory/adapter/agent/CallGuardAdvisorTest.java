package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.CostGuard;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.testsupport.OfflineProviders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CallGuardAdvisorTest {

    private final CallGuardAdvisor advisor = new CallGuardAdvisor(OfflineProviders.of(ModelProvider.ANTHROPIC));

    @Test
    void aTracedReplyWithoutToolCallsGoesThrough() {
        ChatClientResponse response = response(new ChatResponse(List.of(new Generation(new AssistantMessage("ok")))));

        assertThat(this.advisor.adviseCall(traced(new Prompt("hi")), answering(response))).isSameAs(response);
        assertThat(this.advisor.adviseCall(traced(new Prompt("hi")), answering(new ChatClientResponse(null, Map.of()))))
                .isNotNull();
        assertThat(this.advisor.getName()).isEqualTo("factory-call-guard");
        assertThat(this.advisor.getOrder()).isEqualTo(CallGuardAdvisor.ORDER);
    }

    @Test
    void anUnknownToolIsRefusedWhenCallbacksAreMissingOrEmpty() {
        ChatResponse tools = toolReply("missing");
        assertThatThrownBy(() -> this.advisor.adviseCall(traced(toolPrompt(null)), answering(response(tools))))
                .isInstanceOf(StepFailureException.class)
                .extracting(failure -> ((StepFailureException) failure).failure().reason())
                .isEqualTo(ReasonCode.UNKNOWN_TOOL.code());
        assertThatThrownBy(() -> this.advisor.adviseCall(traced(toolPrompt(List.of())), answering(response(tools))))
                .isInstanceOf(StepFailureException.class);
        ToolCallback lookup = mock(ToolCallback.class);
        when(lookup.getToolDefinition()).thenReturn(ToolDefinition.builder().name("lookup").description("d")
                .inputSchema("{}").build());
        assertThat(this.advisor.adviseCall(traced(toolPrompt(List.of(lookup))),
                answering(response(toolReply("lookup"))))).isNotNull();
        assertThat(this.advisor.adviseCall(traced(new Prompt("hi")), answering(response(tools)))).isNotNull();
    }

    private static ChatClientRequest traced(Prompt prompt) {
        CallTrace trace = new CallTrace(new AgentId("probe"), "test", new CalibratedTokenEstimator(String::length, 1),
                100_000, RunBudget.unlimited(), CostGuard.none(), ContextSettings.defaults(), AgentObserver.none());
        return new ChatClientRequest(prompt, Map.of(CallTrace.KEY, trace));
    }

    private static Prompt toolPrompt(List<ToolCallback> callbacks) {
        ToolCallingChatOptions.Builder options = ToolCallingChatOptions.builder();
        if (callbacks != null) {
            options.toolCallbacks(callbacks);
        }
        return new Prompt("hi", options.build());
    }

    private static ChatResponse toolReply(String name) {
        AssistantMessage message = AssistantMessage.builder().content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall("1", "function", name, "{}"))).build();
        return new ChatResponse(List.of(new Generation(message)));
    }

    private static ChatClientResponse response(ChatResponse chat) {
        return new ChatClientResponse(chat, Map.of());
    }

    private static CallAdvisorChain answering(ChatClientResponse response) {
        return new CallAdvisorChain() {
            @Override
            public ChatClientResponse nextCall(ChatClientRequest request) {
                return response;
            }

            @Override
            public List<CallAdvisor> getCallAdvisors() {
                return List.of();
            }

            @Override
            public CallAdvisorChain copy(CallAdvisor after) {
                return this;
            }
        };
    }
}
