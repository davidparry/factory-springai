package com.davidparry.factory.adapter.llm;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;

import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptUsage;

/**
 * Everything that differs from one model provider to the next: its chat model, the options and
 * settings it takes, what its errors and headers say, where it publishes model limits, and how it
 * names finish reasons. There is one bean per provider, so a provider is added with a
 * {@link ModelProvider} constant and one of these, and no other class branches on the provider.
 */
public interface ProviderSupport {

    /** Keys a provider may not take, each named the way {@code factory.models} names it. */
    Set<String> OPTIONAL_KEYS = Set.of("top-k", "seed", "effort", "think", "num-ctx", "prompt-cache",
            "prompt-cache-ttl");

    /** The provider this support answers for. */
    ModelProvider provider();

    /** The chat model the provider's starter configured; empty when the starter configured none. */
    Optional<ChatModel> chatModel();

    /**
     * The provider's own options builder, holding the model, the output limit and the keys only it
     * takes. A provider builder, not the portable one, because Spring AI merges a provider's extra
     * fields only from a builder of the same family. Portable sampling is added by the caller.
     */
    ChatOptions.Builder<?> options(ResolvedModel model);

    /** Which of {@link #OPTIONAL_KEYS} the provider sends; the others are dropped or refused. */
    Set<String> keys();

    /** Refuses settings the provider would not serve as profiled, naming the key to fix. */
    default void requireServable(ModelSettings.Merged merged, ModelProfile profile) {
    }

    /** What one of the provider's own exceptions means; empty for any other exception. */
    default Optional<StepFailure> classify(Throwable error) {
        return Optional.empty();
    }

    /** Whether an error body says the request does not fit the model's window. Bodies are searched, never quoted. */
    default boolean contextFull(String body) {
        return false;
    }

    /** How long one of the provider's own exceptions asked callers to wait. */
    default Optional<Duration> retryAfter(Throwable error) {
        return Optional.empty();
    }

    /** Where the provider publishes its models' limits; empty when it publishes none. */
    default Optional<ModelLimitsSource> limitsSource() {
        return Optional.empty();
    }

    /** What the model's settings rely on that its reported capabilities leave out, as notes for the limits check. */
    default List<String> missingCapabilities(ResolvedModel model, Set<String> capabilities) {
        return List.of();
    }

    /**
     * Whether the provider may drop the start of a prompt that overflows the window and answer as if
     * nothing happened, so a reply that read far fewer tokens than were sent has to be refused.
     */
    default boolean cutsLongPrompts() {
        return false;
    }

    /**
     * Whether the provider caches the prompts it is sent without being asked, so no setting turns its
     * cache on or off and any call may read the calls before it.
     */
    default boolean cachesByItself() {
        return false;
    }

    /**
     * One reply's prompt tokens by how the provider bills them. The default counts the whole prompt as
     * read fresh, which is right for a provider that reports no prompt cache.
     */
    default PromptUsage promptUsage(Usage usage) {
        return PromptUsage.uncached(count(usage.getPromptTokens()));
    }

    /** How the provider names the reasons a reply ends; any but a normal end fails the attempt. */
    FinishReasons finishReasons();

    /** A token count a provider may leave out, as 0 when it does. */
    static long count(Number reported) {
        return reported == null ? 0 : Math.max(0, reported.longValue());
    }
}
