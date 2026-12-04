package com.davidparry.factory.adapter.llm;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.FinishReasonCategory;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;

/**
 * What a reply's finish reason says about it, read from the {@link FinishReasonCategory} Spring AI
 * puts on every generation, so no provider keeps a table of its own: Anthropic's
 * {@code max_tokens} and OpenAI's and Ollama's {@code length} are all {@code TRUNCATED}. A normal
 * stop, a tool call or a missing reason is no failure. Spring AI files a request that overflowed
 * the context window under {@code TRUNCATED} too, so that raw reason is told apart from a reply cut
 * at the output limit. Spring AI's tool loop reports its own reason, the same for every provider.
 */
public final class FinishReasons {

    private static final String TOOL_LIMIT = ToolCallLimitExceededException.FINISH_REASON.toLowerCase(Locale.ROOT);

    private static final Set<String> OVERFLOWED = Set.of("context_window_exceeded", "model_context_window_exceeded");

    private FinishReasons() {
    }

    /** How a reply whose generation carries {@code metadata} fails; empty for a normal, tool-call or missing reason. */
    public static Optional<StepFailure> check(ChatGenerationMetadata metadata) {
        if (metadata == null) {
            return Optional.empty();
        }
        String reason = lower(metadata.getFinishReason());
        return switch (Objects.requireNonNullElse(metadata.getFinishReasonCategory(), FinishReasonCategory.UNSPECIFIED)) {
            case COMPLETED, TOOL_CALL, UNSPECIFIED -> Optional.empty();
            case TRUNCATED -> Optional.of(OVERFLOWED.contains(reason)
                    ? new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET, "the provider's context window was exceeded")
                    : new StepFailure.Semantic(ReasonCode.OUTPUT_TRUNCATED, "the reply stopped at the output limit"));
            case FILTERED -> Optional.of(new StepFailure.Fatal(ReasonCode.REFUSED,
                    FinishReasonCategory.categorize(reason) == FinishReasonCategory.FILTERED
                            ? "the provider declined to answer (" + code(reason) + ")"
                            : "the provider declined to answer"));
            case OTHER -> toolLoop(reason).or(() -> Optional.of(new StepFailure.Semantic(ReasonCode.UNEXPECTED_FINISH,
                    "the reply ended with finish reason " + code(reason))));
        };
    }

    /**
     * What a reply the tool loop wrote itself says. It answers a spent call limit without asking the
     * model, so that reply never reaches the check on each model call; any other reason is left to it.
     */
    public static Optional<StepFailure> toolLoop(String finishReason) {
        if (!TOOL_LIMIT.equals(lower(finishReason))) {
            return Optional.empty();
        }
        return Optional.of(new StepFailure.Semantic(ReasonCode.TOOL_LIMIT,
                "the tool call limit was reached before a final answer"));
    }

    private static String lower(String reason) {
        return reason == null ? "" : reason.trim().toLowerCase(Locale.ROOT);
    }

    private static String code(String reason) {
        String cleaned = reason.replaceAll("[^a-z0-9_]", "");
        return cleaned.length() > 40 ? cleaned.substring(0, 40) : cleaned;
    }
}
