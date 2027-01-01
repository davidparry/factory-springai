package com.davidparry.factory.adapter.graph;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.FinishReasonCategory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import static org.assertj.core.api.Assertions.assertThat;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailureException;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** A reply with text goes through, and one without fails the call. */
class EmptyReplyAdvisorTest {

    private static final ChatClientRequest REQUEST = new ChatClientRequest(new Prompt("Triage this pass"), Map.of());

    private final EmptyReplyAdvisor advisor = new EmptyReplyAdvisor();

    @Test
    void aReplyWithTextGoesThroughAsItCame() {
        ChatClientResponse response = response(new ChatResponse(List.of(generation("{\"agent\":\"readiness\"}"))));

        assertThat(this.advisor.adviseCall(REQUEST, answering(response))).isSameAs(response);
    }

    @Test
    void aCallWithNoReplyOrOnlyBlankTextFails() {
        for (ChatClientResponse response : List.of(response(null), response(new ChatResponse(List.of())),
                response(new ChatResponse(List.of(generation(" ")))),
                response(new ChatResponse(List.of(new Generation(AssistantMessage.builder().build())))),
                response(new ChatResponse(List.of(new Generation(null)))))) {
            assertThatExceptionOfType(EmptyReplyAdvisor.EmptyReply.class)
                    .isThrownBy(() -> this.advisor.adviseCall(REQUEST, answering(response)))
                    .withMessage("empty reply");
        }
    }

    @Test
    void aProviderContextFinishIsDistinguishedFromAnEmptyReply() {
        Generation overflow = new Generation(new AssistantMessage(""),
                ChatGenerationMetadata.builder().finishReason("context_window_exceeded")
                        .finishReasonCategory(FinishReasonCategory.TRUNCATED).build());
        ChatClientResponse response = response(new ChatResponse(List.of(overflow)));

        assertThatExceptionOfType(StepFailureException.class)
                .isThrownBy(() -> this.advisor.adviseCall(REQUEST, answering(response)))
                .satisfies(error -> assertThat(error.failure().is(ReasonCode.CONTEXT_BUDGET)).isTrue());
    }

    @Test
    void itRunsOutsideTheToolLoopUnderItsOwnName() {
        assertThat(this.advisor.getName()).isEqualTo("factory-empty-reply");
        assertThat(this.advisor.getOrder()).isEqualTo(EmptyReplyAdvisor.ORDER);
    }

    private static Generation generation(String text) {
        return new Generation(new AssistantMessage(text));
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
