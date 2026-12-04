package com.davidparry.factory.testsupport;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * The improvement agents' chat clients, for the improvement workflow's tests and the agent bench.
 * Each call goes to one {@link Answer} with the agent it is for and the text of its system and user
 * messages, the user text ending with the format instructions of the reply's schema. A null answer
 * is an empty reply.
 */
public final class ImprovementModels implements Function<AgentId, ChatClient.Builder> {

    /** The reply text a model gives one improvement agent's call. */
    @FunctionalInterface
    public interface Answer {

        String ask(AgentId agent, String system, String user);
    }

    private final Answer answer;

    public ImprovementModels(Answer answer) {
        this.answer = Objects.requireNonNull(answer, "answer");
    }

    @Override
    public ChatClient.Builder apply(AgentId agent) {
        ChatModel model = prompt -> {
            String reply = this.answer.ask(agent, prompt.getSystemMessage().getText(),
                    prompt.getUserMessage().getText());
            return new ChatResponse(List.of(new Generation(new AssistantMessage(reply == null ? "" : reply))));
        };
        return ChatClient.builder(model);
    }
}
