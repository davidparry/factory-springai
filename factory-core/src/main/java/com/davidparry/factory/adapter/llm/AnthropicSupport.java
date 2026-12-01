package com.davidparry.factory.adapter.llm;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import com.anthropic.core.http.Headers;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicRetryableException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.models.ErrorType;
import com.anthropic.models.messages.CacheCreation;
import com.anthropic.models.messages.OutputConfig;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicCacheTtl;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.metadata.AnthropicRateLimit;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.metadata.RateLimit;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;

import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptUsage;

/**
 * Claude through the Anthropic API: effort, the prompt cache, Anthropic's error types and rate-limit
 * headers, limits from its Models API, and its stop reasons. It takes no seed.
 */
public final class AnthropicSupport implements ProviderSupport {

    static final Set<String> EFFORTS = Set.of("low", "medium", "high", "xhigh", "max");

    static final Set<String> CACHE_TTLS = Set.of("5m", ResolvedModel.HOUR);

    private static final String NAME = "Anthropic";

    private static final List<String> SPEND_LIMIT_MARKERS = List.of("spend_limit", "spend limit", "usage limits");

    private static final FinishReasons FINISH_REASONS = FinishReasons.normal("end_turn", "stop_sequence", "tool_use")
            .truncated("max_tokens")
            .refused("refusal")
            .overflowed("model_context_window_exceeded");

    private final AnthropicChatModel model;

    /** {@code model} is {@code null} when the starter configured none. */
    public AnthropicSupport(AnthropicChatModel model) {
        this.model = model;
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.ANTHROPIC;
    }

    @Override
    public Optional<ChatModel> chatModel() {
        return Optional.ofNullable(this.model);
    }

    @Override
    public ChatOptions.Builder<?> options(ResolvedModel resolved) {
        AnthropicChatOptions.Builder builder = AnthropicChatOptions.builder()
                .model(resolved.model())
                .maxTokens(resolved.maxTokens());
        if (resolved.effort() != null) {
            builder.effort(OutputConfig.Effort.of(resolved.effort()));
        }
        return builder.cacheOptions(cacheOptions(resolved));
    }

    /**
     * Breakpoints after the tools and the system prompt, and for the conversation after the last user
     * message and the last tool result too, so each round of a tool loop reads the rounds before it.
     * Every breakpoint lasts as long, because Anthropic refuses one that outlives a breakpoint before it.
     */
    static AnthropicCacheOptions cacheOptions(ResolvedModel resolved) {
        AnthropicCacheTtl ttl = ResolvedModel.HOUR.equals(resolved.promptCacheTtl()) ? AnthropicCacheTtl.ONE_HOUR
                : AnthropicCacheTtl.FIVE_MINUTES;
        AnthropicCacheOptions.Builder options = AnthropicCacheOptions.builder();
        for (MessageType type : MessageType.values()) {
            options.messageTypeTtl(type, ttl);
        }
        return switch (resolved.promptCache()) {
            case OFF -> AnthropicCacheOptions.disabled();
            case SYSTEM -> options.strategy(AnthropicCacheStrategy.SYSTEM_AND_TOOLS).build();
            case CONVERSATION -> options.strategy(AnthropicCacheStrategy.CONVERSATION_HISTORY)
                    .cacheToolResults(true)
                    .build();
        };
    }

    @Override
    public Set<String> keys() {
        return Set.of("top-k", "effort", "prompt-cache", "prompt-cache-ttl");
    }

    @Override
    public void requireServable(ModelSettings.Merged merged, ModelProfile profile) {
        String effort = merged.settings().effort();
        if (effort != null && !EFFORTS.contains(effort.toLowerCase(Locale.ROOT))) {
            throw new IllegalStateException("%s must be one of low, medium, high, xhigh or max, not '%s'"
                    .formatted(merged.keyOf("effort"), effort));
        }
        String ttl = merged.settings().promptCacheTtl();
        if (ttl != null && !CACHE_TTLS.contains(ttl.toLowerCase(Locale.ROOT))) {
            throw new IllegalStateException("%s must be 5m or 1h, not '%s'"
                    .formatted(merged.keyOf("prompt-cache-ttl"), ttl));
        }
    }

    @Override
    public Optional<StepFailure> classify(Throwable error) {
        return Optional.ofNullable(switch (error) {
            case AnthropicServiceException service -> spendLimited(service)
                    ? ProviderFailureClassifier.spendLimit(service.statusCode(), NAME)
                    : ProviderFailureClassifier.byStatus(service.statusCode(), NAME, false);
            case AnthropicIoException io -> ProviderFailureClassifier.unreachable(NAME);
            case AnthropicRetryableException retryable -> ProviderFailureClassifier.unreachable(NAME);
            default -> null;
        });
    }

    /** The {@code retry-after} header, or else the later of the rate-limit reset times. */
    @Override
    public Optional<Duration> retryAfter(Throwable error) {
        if (!(error instanceof AnthropicServiceException service)) {
            return Optional.empty();
        }
        Headers headers = service.headers();
        Optional<Duration> asked = ProviderFailureClassifier.firstWait(headers.values("retry-after"), false);
        if (asked.isPresent()) {
            return asked;
        }
        try {
            RateLimit limits = AnthropicRateLimit.from(headers);
            return Stream.of(limits.getRequestsReset(), limits.getTokensReset())
                    .filter(Objects::nonNull)
                    .filter(Duration::isPositive)
                    .max(Comparator.naturalOrder());
        }
        catch (RuntimeException unreadable) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<ModelLimitsSource> limitsSource() {
        return Optional.ofNullable(this.model).map(chat -> new AnthropicLimitsSource(chat.getAnthropicClient()));
    }

    @Override
    public List<String> missingCapabilities(ResolvedModel model, Set<String> capabilities) {
        return model.effort() != null && !capabilities.contains("effort")
                ? List.of("lists no effort capability, but the role sets one")
                : List.of();
    }

    @Override
    public FinishReasons finishReasons() {
        return FINISH_REASONS;
    }

    /**
     * Anthropic's input tokens leave out what was read from or written to the cache, so the three add
     * up to the prompt. They are taken from the SDK's usage when it reports them, because Spring AI may
     * fold the cache into its prompt tokens, and only the SDK's usage splits the writes by lifetime,
     * where hour-long ones cost more.
     */
    @Override
    public PromptUsage promptUsage(Usage usage) {
        if (usage.getNativeUsage() instanceof com.anthropic.models.messages.Usage reported
                && reported._inputTokens().asKnown().isPresent()) {
            long written = ProviderSupport.count(reported.cacheCreationInputTokens().orElse(null));
            long hour = Math.min(written, ProviderSupport.count(
                    reported.cacheCreation().map(CacheCreation::ephemeral1hInputTokens).orElse(null)));
            return new PromptUsage(ProviderSupport.count(reported.inputTokens()),
                    ProviderSupport.count(reported.cacheReadInputTokens().orElse(null)), written - hour, hour);
        }
        return new PromptUsage(ProviderSupport.count(usage.getPromptTokens()),
                ProviderSupport.count(usage.getCacheReadInputTokens()),
                ProviderSupport.count(usage.getCacheWriteInputTokens()), 0);
    }

    /**
     * Anthropic marks a reached spend limit with the {@code billing_error} type, or answers 429
     * {@code enforced_spend_limit_reached} for a tier cap and 400 for a limit set on the console.
     * The body is searched, never quoted.
     */
    static boolean spendLimited(AnthropicServiceException service) {
        try {
            if (service.errorType().filter(ErrorType.BILLING_ERROR::equals).isPresent()) {
                return true;
            }
            int status = service.statusCode();
            if (status != 429 && status != 400) {
                return false;
            }
            String body = String.valueOf(service.body()).toLowerCase(Locale.ROOT);
            return SPEND_LIMIT_MARKERS.stream().anyMatch(body::contains);
        }
        catch (RuntimeException unreadable) {
            return false;
        }
    }
}
