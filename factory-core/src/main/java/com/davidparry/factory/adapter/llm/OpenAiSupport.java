package com.davidparry.factory.adapter.llm;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import com.openai.errors.OpenAIIoException;
import com.openai.errors.OpenAIRetryableException;
import com.openai.errors.OpenAIServiceException;
import com.openai.models.completions.CompletionUsage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.responses.OpenAiResponsesChatOptions;
import org.springframework.ai.openai.responses.OpenAiResponsesException;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.model.Thinking;

/**
 * OpenAI, and any OpenAI-compatible endpoint reached through {@code spring.ai.openai.base-url}.
 * The shipped client is the Responses API, which is the only OpenAI surface that combines
 * reasoning with tool calls on {@code gpt-6.1-sol}. Chat Completions stays available for an
 * endpoint that speaks only that API: reasoning models then take {@code max_completion_tokens},
 * and a seed is sent. Both surfaces report OpenAI's error codes and retry headers. Neither takes
 * top-k, and neither publishes model limits, so profiles are trusted as written.
 */
public final class OpenAiSupport implements ProviderSupport {

    private static final String NAME = "OpenAI";

    private static final String INSUFFICIENT_QUOTA = "insufficient_quota";

    /** A provider error code that is safe to store: letters, digits, dots, underscores and hyphens. */
    private static final Pattern SAFE_CODE = Pattern.compile("[A-Za-z0-9_.-]+");

    /**
     * Error codes OpenAI sends with a 429 when the account, its organization or its project may spend no
     * more until a limit resets or is raised, unlike a rate limit, which clears in seconds.
     */
    private static final Set<String> SPEND_LIMIT_CODES = Set.of(INSUFFICIENT_QUOTA,
            "organization_spend_limit_exceeded", "project_spend_limit_exceeded", "organization_usage_limit_exceeded",
            "credit_balance_exhausted");

    private final ChatModel model;

    /** {@code model} is {@code null} when the starter configured none; options then follow the Responses API. */
    public OpenAiSupport(ChatModel model) {
        this.model = model;
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.OPENAI;
    }

    @Override
    public Optional<ChatModel> chatModel() {
        return Optional.ofNullable(this.model);
    }

    /**
     * The Responses API takes {@code max_output_tokens}. Chat Completions reasoning models refuse
     * {@code max_tokens} and take {@code max_completion_tokens} instead.
     */
    @Override
    public ChatOptions.Builder<?> options(ResolvedModel resolved) {
        if (chatCompletions()) {
            OpenAiChatOptions.Builder builder = OpenAiChatOptions.builder().model(resolved.model());
            if (resolved.profile().thinking() == Thinking.ALWAYS) {
                builder.maxCompletionTokens(resolved.maxTokens());
            }
            else {
                builder.maxTokens(resolved.maxTokens());
            }
            if (resolved.seed() != null) {
                builder.seed(resolved.seed());
            }
            return builder;
        }
        return OpenAiResponsesChatOptions.builder().model(resolved.model()).maxOutputTokens(resolved.maxTokens());
    }

    @Override
    public Set<String> keys() {
        return chatCompletions() ? Set.of("seed") : Set.of();
    }

    @Override
    public Optional<StepFailure> classify(Throwable error) {
        return Optional.ofNullable(switch (error) {
            case OpenAIServiceException service -> spendLimited(service)
                    ? ProviderFailureClassifier.spendLimit(service.statusCode(), NAME)
                    : ProviderFailureClassifier.byStatus(service.statusCode(), NAME, false);
            case OpenAIIoException io -> ProviderFailureClassifier.unreachable(NAME);
            case OpenAIRetryableException retryable -> ProviderFailureClassifier.unreachable(NAME);
            case OpenAiResponsesException failed -> new StepFailure.Fatal(ReasonCode.UNEXPECTED, failedDetail(failed));
            default -> null;
        });
    }

    /** {@code retry-after-ms}, or else {@code retry-after}. */
    @Override
    public Optional<Duration> retryAfter(Throwable error) {
        if (!(error instanceof OpenAIServiceException service)) {
            return Optional.empty();
        }
        return ProviderFailureClassifier.firstWait(service.headers().values("retry-after-ms"), true)
                .or(() -> ProviderFailureClassifier.firstWait(service.headers().values("retry-after"), false));
    }

    /** OpenAI caches every prompt over its minimum length, with no breakpoints to place. */
    @Override
    public boolean cachesByItself() {
        return true;
    }

    /**
     * OpenAI counts cache reads and writes inside the prompt. Chat Completions passes the reads on
     * Spring AI's usage and leaves the writes on the SDK's {@link CompletionUsage}. The Responses
     * API puts both counts on Spring AI's usage.
     */
    @Override
    public PromptUsage promptUsage(Usage usage) {
        long prompt = ProviderSupport.count(usage.getPromptTokens());
        long read = Math.min(prompt, ProviderSupport.count(usage.getCacheReadInputTokens()));
        long written = usage.getNativeUsage() instanceof CompletionUsage reported
                ? Math.min(prompt - read, ProviderSupport.count(reported.promptTokensDetails()
                        .flatMap(CompletionUsage.PromptTokensDetails::cacheWriteTokens).orElse(null)))
                : Math.min(prompt - read, ProviderSupport.count(usage.getCacheWriteInputTokens()));
        return new PromptUsage(prompt - read - written, read, written, 0);
    }

    /**
     * OpenAI answers 429 with one of {@link #SPEND_LIMIT_CODES} as the code, or {@code insufficient_quota}
     * as the type, when a spend limit or the credit is used up.
     */
    static boolean spendLimited(OpenAIServiceException service) {
        try {
            return service.statusCode() == 429 && (service.code().filter(SPEND_LIMIT_CODES::contains).isPresent()
                    || service.type().filter(INSUFFICIENT_QUOTA::equals).isPresent());
        }
        catch (RuntimeException unreadable) {
            return false;
        }
    }

    /** Chat Completions only when that is the model the starter configured. */
    private boolean chatCompletions() {
        return this.model instanceof OpenAiChatModel;
    }

    /** The failed-run code when it is a token; never the provider message, which can echo the request. */
    private static String failedDetail(OpenAiResponsesException failed) {
        String code = failed.getCode();
        if (code != null && SAFE_CODE.matcher(code).matches()) {
            return "OpenAI response failed: " + code;
        }
        return "OpenAI response failed";
    }
}
