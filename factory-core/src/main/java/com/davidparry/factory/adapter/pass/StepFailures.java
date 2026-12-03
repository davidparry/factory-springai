package com.davidparry.factory.adapter.pass;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.validation.ConstraintViolation;

import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicRetryableException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.models.ErrorType;
import com.embabel.agent.api.validation.guardrails.GuardRailViolationException;
import com.embabel.agent.core.support.InvalidLlmReturnFormatException;
import com.embabel.agent.core.support.InvalidLlmReturnTypeException;
import com.embabel.agent.spi.loop.MaxIterationsExceededException;
import com.embabel.chat.EmptyLlmResponseException;
import com.openai.errors.OpenAIIoException;
import com.openai.errors.OpenAIRetryableException;
import com.openai.errors.OpenAIServiceException;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.design.CoversDraft;
import com.davidparry.factory.domain.design.TracesToDraft;

/**
 * Sorts what a step's try threw into the failure classes a run decides by, looking through wrapping
 * exceptions for the first one it knows. An output Embabel could not bind is unparseable, one that
 * broke a constraint is schema-invalid, or traceability when the constraint was the trace to the
 * draft. A provider's refusal is read by its status code. The details name at most a status code, an
 * exception type or a constraint's message, never a provider's body, which can echo the request.
 */
public final class StepFailures {

    static final int MAX_DEPTH = 12;

    /** Spring AI's retry handler writes {@code 404 - body} or {@code HTTP 404 - body}. */
    private static final Pattern LEADING_STATUS = Pattern.compile("^\\s*(?:HTTP\\s+)?(\\d{3})\\b");

    private static final List<String> ANTHROPIC_SPEND_MARKERS = List.of("spend_limit", "spend limit", "usage limits");

    private static final Set<String> OPENAI_SPEND_CODES = Set.of("insufficient_quota",
            "organization_spend_limit_exceeded", "project_spend_limit_exceeded", "organization_usage_limit_exceeded",
            "credit_balance_exhausted");

    /** The body text Ollama answers with when the prompt does not fit the context window. */
    private static final String OLLAMA_CONTEXT_FULL = "exceeds the available context size";

    private StepFailures() {
    }

    /** The failure {@code error} is; fatal and {@code unexpected} when nothing in its chain is known. */
    public static StepFailure classify(Throwable error) {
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

    private static Optional<StepFailure> known(Throwable error) {
        return Optional.ofNullable(switch (error) {
            case InvalidLlmReturnTypeException invalid -> invalid(invalid.getConstraintViolations());
            case InvalidLlmReturnFormatException format ->
                new StepFailure.Semantic(ReasonCode.UNPARSEABLE, "the reply did not bind to the output type");
            case StepFailedException decided -> decided.failure();
            case GuardRailViolationException guard -> guard(guard);
            case MaxIterationsExceededException loop ->
                new StepFailure.Semantic(ReasonCode.TOOL_LIMIT, "the model kept calling tools past the loop's limit");
            case EmptyLlmResponseException empty -> new StepFailure.Semantic(ReasonCode.EMPTY_OUTPUT, "the model returned nothing");
            case AnthropicServiceException service -> anthropicSpend(service)
                    ? spendLimit(service.statusCode(), "anthropic")
                    : byStatus(service.statusCode(), "anthropic", false);
            case AnthropicIoException io -> unreachable("anthropic");
            case AnthropicRetryableException retryable -> unreachable("anthropic");
            case OpenAIServiceException service -> openAiSpend(service)
                    ? spendLimit(service.statusCode(), "openai")
                    : byStatus(service.statusCode(), "openai", false);
            case OpenAIIoException io -> unreachable("openai");
            case OpenAIRetryableException retryable -> unreachable("openai");
            case NonTransientAiException rejected -> fromMessage(rejected.getMessage(), false);
            case TransientAiException unavailable -> fromMessage(unavailable.getMessage(), true);
            case RestClientResponseException response -> byStatus(response.getStatusCode().value(), "the provider",
                    contextFull(response.getResponseBodyAsString()));
            case ResourceAccessException access -> unreachable("the provider");
            case tools.jackson.core.JacksonException json ->
                new StepFailure.Semantic(ReasonCode.UNPARSEABLE, "the reply did not parse");
            case HttpTimeoutException timeout -> timedOut();
            case TimeoutException timeout -> timedOut();
            case IOException io ->
                new StepFailure.Transient(ReasonCode.IO, "the call failed with " + io.getClass().getSimpleName());
            default -> null;
        });
    }

    private static StepFailure invalid(Set<? extends ConstraintViolation<?>> violations) {
        boolean traced = violations.stream().map(violation -> violation.getConstraintDescriptor().getAnnotation())
                .anyMatch(annotation -> annotation instanceof TracesToDraft || annotation instanceof CoversDraft);
        String detail = String.join("; ", violations.stream()
                .map(violation -> (violation.getPropertyPath().toString().isEmpty() ? ""
                        : violation.getPropertyPath() + ": ") + violation.getMessage())
                .sorted().toList());
        return new StepFailure.Semantic(traced ? ReasonCode.TRACEABILITY : ReasonCode.SCHEMA_INVALID, detail);
    }

    private static StepFailure fromMessage(String message, boolean transientByDefault) {
        Matcher status = LEADING_STATUS.matcher(message == null ? "" : message);
        if (status.find()) {
            return byStatus(Integer.parseInt(status.group(1)), "the provider", contextFull(message));
        }
        return transientByDefault
                ? new StepFailure.Transient(ReasonCode.PROVIDER_UNAVAILABLE, "the provider failed the call")
                : new StepFailure.Fatal(ReasonCode.REJECTED, "the provider refused the call");
    }

    private static boolean contextFull(String body) {
        return body != null && body.contains(OLLAMA_CONTEXT_FULL);
    }

    /**
     * A prompt over the model's budget cannot fit on a retry, and a model that has used up its spend
     * budget is not asked; any other guard refusing the call is fatal too.
     */
    private static StepFailure guard(GuardRailViolationException guard) {
        return switch (guard.getGuard()) {
            case "TokenBudgetGuardRail" -> new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET,
                    "the prompt is larger than the model takes");
            case "SpendGuardRail" -> new StepFailure.Fatal(ReasonCode.BUDGET,
                    "every model the role may use has used up a spend budget");
            default -> new StepFailure.Fatal(ReasonCode.UNEXPECTED, "guard " + guard.getGuard() + " refused the call");
        };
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

    private static StepFailure spendLimit(int status, String provider) {
        return new StepFailure.Fatal(ReasonCode.SPEND_LIMIT,
                "HTTP %d from %s: the account's spend limit is reached".formatted(status, provider));
    }

    private static StepFailure unreachable(String provider) {
        return new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE, provider + " could not be reached");
    }

    private static StepFailure timedOut() {
        return new StepFailure.Transient(ReasonCode.TIMEOUT, "the call timed out");
    }

    /**
     * Anthropic marks a reached spend limit with the {@code billing_error} type, or answers 429 for a
     * tier cap and 400 for a limit set on the console. The body is searched, never quoted.
     */
    private static boolean anthropicSpend(AnthropicServiceException service) {
        try {
            if (service.errorType().filter(ErrorType.BILLING_ERROR::equals).isPresent()) {
                return true;
            }
            int status = service.statusCode();
            if (status != 429 && status != 400) {
                return false;
            }
            String body = String.valueOf(service.body()).toLowerCase(Locale.ROOT);
            return ANTHROPIC_SPEND_MARKERS.stream().anyMatch(body::contains);
        }
        catch (RuntimeException unreadable) {
            return false;
        }
    }

    /** OpenAI answers 429 with a spend-limit code, or {@code insufficient_quota} as the type. */
    private static boolean openAiSpend(OpenAIServiceException service) {
        try {
            return service.statusCode() == 429 && (service.code().filter(OPENAI_SPEND_CODES::contains).isPresent()
                    || service.type().filter("insufficient_quota"::equals).isPresent());
        }
        catch (RuntimeException unreadable) {
            return false;
        }
    }
}
