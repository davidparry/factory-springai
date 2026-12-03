package com.davidparry.factory.bench;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.api.event.AgentProcessEvent;
import com.embabel.agent.api.event.AgenticEventListener;
import com.embabel.agent.api.event.LlmRequestEvent;
import com.embabel.agent.api.event.LlmResponseEvent;
import com.embabel.agent.api.event.ToolCallRequestEvent;
import com.embabel.chat.Message;
import com.embabel.common.ai.prompt.PromptContributor;

/**
 * The model and tool calls of the process a case runs in, as Embabel publishes them: each model
 * request, its prompt contributions first, with the reply that answered it, an unanswered one with
 * an empty reply, and each tool call with its input. A tool call is the agent's whose step the
 * process runs.
 */
public final class BenchEvents implements AgenticEventListener {

    private final Map<String, Watch> watched = new ConcurrentHashMap<>();

    private final JsonMapper json;

    public BenchEvents(JsonMapper json) {
        this.json = json;
    }

    /** Starts collecting the calls of process {@code process}, made for agent {@code agent}. */
    Watch watch(String process, String agent) {
        Watch watch = new Watch(agent);
        this.watched.put(process, watch);
        return watch;
    }

    void stop(String process) {
        this.watched.remove(process);
    }

    @Override
    public void onProcessEvent(AgentProcessEvent event) {
        Watch watch = this.watched.get(event.getProcessId());
        if (watch == null) {
            return;
        }
        switch (event) {
            case LlmRequestEvent<?> request -> watch.requested(request);
            case LlmResponseEvent<?> response -> watch.answered(response.getRequest(), reply(response.getResponse()));
            case ToolCallRequestEvent tool -> watch.called(tool.getTool(), tool.getToolInput());
            default -> {
            }
        }
    }

    private String reply(Object response) {
        if (response instanceof String text) {
            return text;
        }
        try {
            return this.json.writeValueAsString(response);
        }
        catch (RuntimeException ex) {
            return String.valueOf(response);
        }
    }

    /** The calls of one process, in the order they were made. */
    static final class Watch {

        private final String agent;

        private final Map<LlmRequestEvent<?>, String> prompts = new LinkedHashMap<>();

        private final Map<LlmRequestEvent<?>, String> replies = new IdentityHashMap<>();

        private final List<CaseRun.ToolCall> tools = new ArrayList<>();

        Watch(String agent) {
            this.agent = agent;
        }

        synchronized void requested(LlmRequestEvent<?> request) {
            StringBuilder prompt = new StringBuilder();
            for (PromptContributor contributor : request.getInteraction().getPromptContributors()) {
                String contribution = contributor.contribution();
                if (!contribution.isBlank()) {
                    prompt.append("SYSTEM\n").append(contribution).append("\n\n");
                }
            }
            for (Message message : request.getMessages()) {
                prompt.append(message.getRole()).append('\n').append(message.getContent()).append("\n\n");
            }
            this.prompts.put(request, prompt.toString());
        }

        synchronized void answered(LlmRequestEvent<?> request, String reply) {
            this.replies.put(request, reply);
        }

        synchronized void called(String tool, String input) {
            this.tools.add(new CaseRun.ToolCall(this.agent, tool, input));
        }

        synchronized List<CaseRun.ModelCall> calls() {
            List<CaseRun.ModelCall> calls = new ArrayList<>();
            this.prompts.forEach((request, prompt) -> calls.add(new CaseRun.ModelCall(request.getInteraction().getId(),
                    request.getLlmMetadata().getName(), prompt, this.replies.getOrDefault(request, ""))));
            return calls;
        }

        synchronized List<CaseRun.ToolCall> tools() {
            return List.copyOf(this.tools);
        }
    }
}
