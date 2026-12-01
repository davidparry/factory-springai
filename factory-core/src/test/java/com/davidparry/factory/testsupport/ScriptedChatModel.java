package com.davidparry.factory.testsupport;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import reactor.core.publisher.Flux;

/**
 * A {@link ChatModel} that replays a queued script instead of calling a provider.
 *
 * <p>Every test layer below E2E uses this, so no test needs a network, an API key or a budget. The
 * script is a queue: each call pops the next turn, which can be text, tool calls, a thrown error or
 * a delay, so multi-turn flows like the clarification loop and the tool-call loop are expressible.
 *
 * <p>Recorded prompts are kept so tests can assert what the application actually sent, which is how
 * the prompt-injection and dedupe checks in later phases get their evidence.
 *
 * <p>A reply carries no finish reason unless one is scripted, because each provider names its own
 * and a missing one reads as a normal stop on all of them.
 */
public class ScriptedChatModel implements ChatModel {

    private final Deque<Turn> script = new ArrayDeque<>();
    private final List<Prompt> recordedPrompts = new CopyOnWriteArrayList<>();
    private ChatOptions options = ToolCallingChatOptions.builder().build();

    public static ScriptedChatModel scripted() {
        return new ScriptedChatModel();
    }

    /** A provider's own default options, such as ones that can carry an output schema. */
    public ScriptedChatModel withOptions(ChatOptions options) {
        this.options = options;
        return this;
    }

    public ScriptedChatModel respondsWith(String content) {
        this.script.add(Turn.text(content));
        return this;
    }

    /** A reply that ends for another reason than a normal stop, such as {@code max_tokens} or {@code refusal}. */
    public ScriptedChatModel respondsWithFinish(String content, String finishReason) {
        this.script.add(new Turn(content, List.of(), null, null, finishReason, null));
        return this;
    }

    /** A reply that reports this usage, so token accounting and truncation checks have real numbers. */
    public ScriptedChatModel respondsWithUsage(String content, int promptTokens, int completionTokens) {
        this.script.add(new Turn(content, List.of(), null, null, null,
                new DefaultUsage(promptTokens, completionTokens, promptTokens + completionTokens)));
        return this;
    }

    /**
     * A reply that also reports prompt tokens read from and written to the provider's cache, as
     * Spring AI passes them on: Anthropic's {@code promptTokens} leave those out, OpenAI's count them.
     */
    public ScriptedChatModel respondsWithUsage(String content, int promptTokens, int completionTokens, long cacheRead,
            long cacheWrite) {
        this.script.add(new Turn(content, List.of(), null, null, null, new DefaultUsage(promptTokens,
                completionTokens, promptTokens + completionTokens, null, cacheRead, cacheWrite)));
        return this;
    }

    public ScriptedChatModel respondsWithToolCall(String toolName, String argumentsJson) {
        this.script.add(Turn.toolCall(toolName, argumentsJson, null));
        return this;
    }

    /** A tool call that reports this usage, so each round of a tool loop is counted and costed. */
    public ScriptedChatModel respondsWithToolCall(String toolName, String argumentsJson, int promptTokens,
            int completionTokens) {
        this.script.add(Turn.toolCall(toolName, argumentsJson,
                new DefaultUsage(promptTokens, completionTokens, promptTokens + completionTokens)));
        return this;
    }

    public ScriptedChatModel fails(RuntimeException error) {
        this.script.add(Turn.error(error));
        return this;
    }

    /** Stands for the process dying mid-call: an {@link Error}, so no retry or failure handling catches it. */
    public ScriptedChatModel crashes() {
        this.script.add(Turn.error(new ProcessCrash()));
        return this;
    }

    /** Forgets the script and the recorded prompts, for tests that share one model across cases. */
    public void reset() {
        this.script.clear();
        this.recordedPrompts.clear();
    }

    /** Models a slow provider so timeout guardrails have something real to trip on. */
    public ScriptedChatModel delaysFor(Duration delay, String content) {
        this.script.add(new Turn(content, List.of(), null, delay, null, null));
        return this;
    }

    /**
     * Tool-calling defaults unless {@link #withOptions} says otherwise, as every real provider model
     * has. Spring AI only attaches tools and runs the tool-call loop when the merged options are
     * tool-calling options.
     */
    @Override
    public ChatOptions getOptions() {
        return this.options;
    }

    public List<Prompt> recordedPrompts() {
        return List.copyOf(this.recordedPrompts);
    }

    public Prompt lastPrompt() {
        if (this.recordedPrompts.isEmpty()) {
            throw new IllegalStateException("No prompt was sent to the model");
        }
        return this.recordedPrompts.get(this.recordedPrompts.size() - 1);
    }

    public int callCount() {
        return this.recordedPrompts.size();
    }

    public boolean isScriptExhausted() {
        return this.script.isEmpty();
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        this.recordedPrompts.add(prompt);
        Turn turn = this.script.poll();
        if (turn == null) {
            throw new IllegalStateException("ScriptedChatModel ran out of script on call %d; the code under test called the model more often than the test expected"
                    .formatted(this.recordedPrompts.size()));
        }
        if (turn.delay() != null && !turn.delay().isZero()) {
            sleep(turn.delay());
        }
        if (turn.error() instanceof RuntimeException error) {
            throw error;
        }
        if (turn.error() instanceof Error error) {
            throw error;
        }
        return toResponse(turn);
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        return Flux.defer(() -> Flux.just(call(prompt)));
    }

    private static ChatResponse toResponse(Turn turn) {
        AssistantMessage message = AssistantMessage.builder()
                .content(turn.content())
                .toolCalls(turn.toolCalls())
                .build();
        ChatGenerationMetadata generationMetadata = ChatGenerationMetadata.builder()
                .finishReason(turn.finishReason())
                .build();
        ChatResponseMetadata metadata = ChatResponseMetadata.builder()
                .id(UUID.randomUUID().toString())
                .model("scripted-test-model")
                .usage(turn.usage() != null ? turn.usage() : new DefaultUsage(0, 0, 0))
                .build();
        return new ChatResponse(List.of(new Generation(message, generationMetadata)), metadata);
    }

    private static void sleep(Duration delay) {
        try {
            Thread.sleep(delay.toMillis());
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while simulating a slow model", ex);
        }
    }

    /** What {@link #crashes()} throws. */
    public static final class ProcessCrash extends Error {

        ProcessCrash() {
            super("The process stopped mid-call", null, false, false);
        }
    }

    private record Turn(String content, List<ToolCall> toolCalls, Throwable error, Duration delay,
            String finishReason, DefaultUsage usage) {

        static Turn text(String content) {
            return new Turn(content, List.of(), null, null, null, null);
        }

        static Turn toolCall(String toolName, String argumentsJson, DefaultUsage usage) {
            List<ToolCall> calls = new ArrayList<>();
            calls.add(new ToolCall(UUID.randomUUID().toString(), "function", toolName, argumentsJson));
            return new Turn("", List.copyOf(calls), null, null, null, usage);
        }

        static Turn error(Throwable error) {
            return new Turn("", List.of(), error, null, null, null);
        }
    }

    /** Convenience for the common "model returns this JSON object" case. */
    public ScriptedChatModel respondsWithJson(Map<String, Object> json) {
        return respondsWith(JsonFixtures.toJson(json));
    }
}
