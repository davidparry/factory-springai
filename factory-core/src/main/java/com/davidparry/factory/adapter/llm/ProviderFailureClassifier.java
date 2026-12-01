package com.davidparry.factory.adapter.llm;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import com.davidparry.factory.domain.agent.FailureClassifier;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.MemoryConflictException;

/**
 * Sorts what a step threw into the classes the step runner retries by, looking through wrapping
 * exceptions for the first one it knows. Each provider's {@link ProviderSupport} reads its own SDK's
 * exceptions; Spring AI's and the HTTP client's are read here. The details it writes name at most a
 * status code or an exception type, and never repeat a message: provider error bodies can echo the
 * request.
 */
public final class ProviderFailureClassifier implements FailureClassifier {

    static final int MAX_DEPTH = 12;

    /**
     * {@code RetryUtils} writes {@code 404 - body}, and the handler Spring AI's retry
     * auto-configuration installs writes {@code HTTP 404 - body}.
     */
    private static final Pattern LEADING_STATUS = Pattern.compile("^\\s*(?:HTTP\\s+)?(\\d{3})\\b");

    private final Providers providers;

    public ProviderFailureClassifier(Providers providers) {
        this.providers = Objects.requireNonNull(providers, "providers");
    }

    @Override
    public StepFailure classify(Throwable error) {
        Throwable current = error;
        for (int depth = 0; current != null && depth < MAX_DEPTH; depth++) {
            Optional<StepFailure> known = known(current);
            if (known.isPresent()) {
                return known.get();
            }
            current = current.getCause();
        }
        return new StepFailure.Fatal(ReasonCode.UNEXPECTED,
                error == null ? "nothing was thrown" : error.getClass().getSimpleName());
    }

    /**
     * How long the provider asked callers to wait: the first wait a provider's own exception gives,
     * or an HTTP response's {@code Retry-After}, found on {@code error} or its causes.
     */
    @Override
    public Optional<Duration> retryAfter(Throwable error) {
        Throwable current = error;
        for (int depth = 0; current != null && depth < MAX_DEPTH; depth++) {
            Optional<Duration> found = waitOf(current);
            if (found.isPresent()) {
                return found;
            }
            current = current.getCause();
        }
        return Optional.empty();
    }

    private Optional<StepFailure> known(Throwable error) {
        StepFailure ours = switch (error) {
            case StepFailureException step -> step.failure();
            case MemoryConflictException conflict ->
                new StepFailure.Conflict(ReasonCode.BOARD_MOVED, "another writer appended to the board first");
            case ModelLimitsException limits ->
                new StepFailure.Fatal(ReasonCode.MODEL_LIMITS, "the model's limits do not allow this call");
            case ToolCallLimitExceededException limit ->
                new StepFailure.Semantic(ReasonCode.TOOL_LIMIT, "the model kept calling tools past the limit");
            default -> null;
        };
        if (ours != null) {
            return Optional.of(ours);
        }
        for (ProviderSupport provider : this.providers.all()) {
            Optional<StepFailure> own = provider.classify(error);
            if (own.isPresent()) {
                return own;
            }
        }
        return Optional.ofNullable(switch (error) {
            case NonTransientAiException rejected -> fromMessage(rejected.getMessage(), false);
            case TransientAiException unavailable -> fromMessage(unavailable.getMessage(), true);
            case RestClientResponseException response -> byStatus(response.getStatusCode().value(), "the provider",
                    contextFull(response.getResponseBodyAsString()));
            case ResourceAccessException access -> unreachable("the provider");
            case tools.jackson.core.JacksonException json ->
                new StepFailure.Semantic(ReasonCode.UNPARSEABLE, "the reply did not parse");
            case com.fasterxml.jackson.core.JacksonException json ->
                new StepFailure.Semantic(ReasonCode.UNPARSEABLE, "the reply did not parse");
            case HttpTimeoutException timeout -> timedOut();
            case TimeoutException timeout -> timedOut();
            case IOException io ->
                new StepFailure.Transient(ReasonCode.IO, "the call failed with " + io.getClass().getSimpleName());
            default -> null;
        });
    }

    private StepFailure fromMessage(String message, boolean transientByDefault) {
        Matcher status = LEADING_STATUS.matcher(message == null ? "" : message);
        if (status.find()) {
            return byStatus(Integer.parseInt(status.group(1)), "the provider", contextFull(message));
        }
        return transientByDefault
                ? new StepFailure.Transient(ReasonCode.PROVIDER_UNAVAILABLE, "the provider failed the call")
                : new StepFailure.Fatal(ReasonCode.REJECTED, "the provider refused the call");
    }

    private boolean contextFull(String body) {
        return body != null && this.providers.all().stream().anyMatch(provider -> provider.contextFull(body));
    }

    private Optional<Duration> waitOf(Throwable error) {
        for (ProviderSupport provider : this.providers.all()) {
            Optional<Duration> asked = provider.retryAfter(error);
            if (asked.isPresent()) {
                return asked;
            }
        }
        if (error instanceof RestClientResponseException response && response.getResponseHeaders() != null) {
            String header = response.getResponseHeaders().getFirst("Retry-After");
            return firstWait(header == null ? List.of() : List.of(header), false);
        }
        return Optional.empty();
    }

    static StepFailure byStatus(int status, String provider, boolean contextFull) {
        String detail = "HTTP %d from %s".formatted(status, provider);
        if (contextFull || status == 413) {
            return new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET,
                    detail + ": the request does not fit the context window");
        }
        if (status == 429) {
            return new StepFailure.Transient(ReasonCode.RATE_LIMITED, detail);
        }
        if (status == 408 || status == 504) {
            return new StepFailure.Transient(ReasonCode.TIMEOUT, detail);
        }
        if (status == 409 || status == 425 || status >= 500) {
            return new StepFailure.Transient(ReasonCode.PROVIDER_UNAVAILABLE, detail);
        }
        return switch (status) {
            case 401, 403 -> new StepFailure.Fatal(ReasonCode.UNAUTHORIZED, detail);
            case 404 -> new StepFailure.Fatal(ReasonCode.NOT_FOUND, detail);
            case 400, 422 -> new StepFailure.Fatal(ReasonCode.BAD_REQUEST, detail);
            default -> new StepFailure.Fatal("http-" + status, detail);
        };
    }

    static StepFailure spendLimit(int status, String provider) {
        return new StepFailure.Fatal(ReasonCode.SPEND_LIMIT,
                "HTTP %d from %s: the account's spend limit is reached".formatted(status, provider));
    }

    static StepFailure unreachable(String provider) {
        return new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE, provider + " could not be reached");
    }

    /** A wait in seconds, or milliseconds; an HTTP date is not read, so the default cooldown applies. */
    static Optional<Duration> firstWait(List<String> values, boolean millis) {
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }
        try {
            double amount = Double.parseDouble(values.getFirst().trim());
            if (amount <= 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
                return Optional.empty();
            }
            return Optional.of(Duration.ofMillis(Math.round(millis ? amount : amount * 1000)));
        }
        catch (NumberFormatException notSeconds) {
            return Optional.empty();
        }
    }

    private static StepFailure timedOut() {
        return new StepFailure.Transient(ReasonCode.TIMEOUT, "the call timed out");
    }
}
