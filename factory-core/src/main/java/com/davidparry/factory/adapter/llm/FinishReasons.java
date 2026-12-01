package com.davidparry.factory.adapter.llm;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.ai.model.tool.ToolCallLimitExceededException;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;

/**
 * What one provider's finish reasons say about a reply. Each provider names the same outcome its
 * own way: Anthropic's {@code max_tokens} is OpenAI's and Ollama's {@code length}. A missing reason
 * is a normal stop, and one the provider is not known to report ends the attempt as unexpected.
 * Spring AI's tool loop reports its own reason, the same for every provider.
 */
public final class FinishReasons {

    private static final String TOOL_LIMIT = ToolCallLimitExceededException.FINISH_REASON.toLowerCase(Locale.ROOT);

    private final Set<String> normal;

    private final Set<String> truncated;

    private final Set<String> refused;

    private final Set<String> overflowed;

    private FinishReasons(Set<String> normal, Set<String> truncated, Set<String> refused, Set<String> overflowed) {
        this.normal = normal;
        this.truncated = truncated;
        this.refused = refused;
        this.overflowed = overflowed;
    }

    /** The reasons a reply that ended as asked carries. */
    public static FinishReasons normal(String... reasons) {
        return new FinishReasons(lower(reasons), Set.of(), Set.of(), Set.of());
    }

    /** The reasons a reply cut at the output limit carries. */
    public FinishReasons truncated(String... reasons) {
        return new FinishReasons(this.normal, lower(reasons), this.refused, this.overflowed);
    }

    /** The reasons the provider gives when it declines to answer. */
    public FinishReasons refused(String... reasons) {
        return new FinishReasons(this.normal, this.truncated, lower(reasons), this.overflowed);
    }

    /** The reasons the provider gives when the request overflowed its context window. */
    public FinishReasons overflowed(String... reasons) {
        return new FinishReasons(this.normal, this.truncated, this.refused, lower(reasons));
    }

    /** How a reply ending with {@code finishReason} fails; empty for a normal or missing reason. */
    public Optional<StepFailure> check(String finishReason) {
        if (finishReason == null || finishReason.isBlank()) {
            return Optional.empty();
        }
        String reason = finishReason.trim().toLowerCase(Locale.ROOT);
        if (this.normal.contains(reason)) {
            return Optional.empty();
        }
        if (this.truncated.contains(reason)) {
            return Optional.of(new StepFailure.Semantic(ReasonCode.OUTPUT_TRUNCATED,
                    "the reply stopped at the output limit"));
        }
        if (this.refused.contains(reason)) {
            return Optional.of(new StepFailure.Fatal(ReasonCode.REFUSED,
                    "the provider declined to answer (" + reason + ")"));
        }
        if (this.overflowed.contains(reason)) {
            return Optional.of(new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET,
                    "the provider's context window was exceeded"));
        }
        return toolLoop(reason).or(() -> Optional.of(new StepFailure.Semantic(ReasonCode.UNEXPECTED_FINISH,
                "the reply ended with finish reason " + code(reason))));
    }

    /**
     * What a reply the tool loop wrote itself says. It answers a spent call limit without asking the
     * model, so that reply never reaches a provider's check; any other reason is left to that check.
     */
    public static Optional<StepFailure> toolLoop(String finishReason) {
        if (finishReason == null || !TOOL_LIMIT.equals(finishReason.trim().toLowerCase(Locale.ROOT))) {
            return Optional.empty();
        }
        return Optional.of(new StepFailure.Semantic(ReasonCode.TOOL_LIMIT,
                "the tool call limit was reached before a final answer"));
    }

    private static Set<String> lower(String... reasons) {
        return Arrays.stream(reasons).map(reason -> reason.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    private static String code(String reason) {
        String cleaned = reason.replaceAll("[^a-z0-9_]", "");
        return cleaned.length() > 40 ? cleaned.substring(0, 40) : cleaned;
    }
}
