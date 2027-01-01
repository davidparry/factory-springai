package com.davidparry.factory.adapter.graph;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.core.Ordered;

import com.davidparry.factory.adapter.llm.FinishReasons;
import com.davidparry.factory.domain.agent.StepFailureException;

/**
 * Fails a call whose final reply has no text, so an improvement agent that answers nothing fails
 * its call rather than reading as a reply that is not JSON.
 */
final class EmptyReplyAdvisor implements CallAdvisor {

    /** Before {@code ToolCallingAdvisor}, so this sees the reply once the tool rounds return. */
    static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 200;

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        ChatClientResponse response = chain.nextCall(request);
        ChatResponse chat = response.chatResponse();
        var result = chat == null ? null : chat.getResult();
        if (result != null) {
            FinishReasons.check(result.getMetadata()).ifPresent(failure -> {
                throw new StepFailureException(failure);
            });
        }
        String text = result == null || result.getOutput() == null ? null : result.getOutput().getText();
        if (text == null || text.isBlank()) {
            throw new EmptyReply();
        }
        return response;
    }

    @Override
    public String getName() {
        return "factory-empty-reply";
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    static final class EmptyReply extends IllegalStateException {

        EmptyReply() {
            super("empty reply");
        }
    }
}
