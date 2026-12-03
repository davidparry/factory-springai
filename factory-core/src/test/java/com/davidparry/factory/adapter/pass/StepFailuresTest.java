package com.davidparry.factory.adapter.pass;

import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeoutException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicRetryableException;
import com.anthropic.errors.BadRequestException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.errors.UnexpectedStatusCodeException;
import com.embabel.agent.api.validation.guardrails.GuardRailViolationException;
import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.support.InvalidLlmReturnFormatException;
import com.embabel.agent.core.support.InvalidLlmReturnTypeException;
import com.embabel.agent.spi.loop.MaxIterationsExceededException;
import com.embabel.chat.EmptyLlmResponseException;
import com.embabel.common.core.validation.ValidationSeverity;
import com.openai.errors.OpenAIIoException;
import com.openai.errors.OpenAIRetryableException;
import com.openai.models.ErrorObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.TaskPlan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StepFailuresTest {

    private static final Headers HEADERS = Headers.builder().build();

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void anOutputThatBrokeAConstraintIsSchemaInvalidAndNamesEachViolation() {
        Set<ConstraintViolation<Named>> violations = VALIDATOR.validate(new Named(" "));

        StepFailure failure = StepFailures.classify(new InvalidLlmReturnTypeException(new Named(" "), violations));

        assertThat(failure).isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, "name: must not be blank"));
    }

    @Test
    void aTaskPlanThatDoesNotTraceToTheDraftIsATraceabilityFailure() {
        ComponentDraft draft = new ComponentDraft(
                List.of(new ComponentDraft.Component("billing", "Billing", "charges", List.of("AC-1"))), "why");
        TaskPlan plan = new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-9", "charge")));
        AgentProcess process = mock(AgentProcess.class);
        when(process.last(ComponentDraft.class)).thenReturn(draft);
        Set<ConstraintViolation<TaskPlan>> violations;
        AgentProcess.Companion.set(process);
        try {
            violations = VALIDATOR.validate(plan);
        }
        finally {
            AgentProcess.Companion.remove();
        }

        StepFailure failure = StepFailures.classify(new IllegalStateException("wrapped",
                new InvalidLlmReturnTypeException(plan, violations)));

        assertThat(failure).isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY,
                "t1 cites AC-9, which no component cites; cite one of AC-1"));
        assertThat(VALIDATOR.validate(plan)).as("outside a run there is nothing to check against").isEmpty();
    }

    @Test
    void embabelsOwnRefusalsKeepTheirMeaning() {
        assertThat(StepFailures.classify(new InvalidLlmReturnFormatException("{not", TaskPlan.class, new IllegalStateException("no"))))
                .isEqualTo(new StepFailure.Semantic(ReasonCode.UNPARSEABLE, "the reply did not bind to the output type"));
        assertThat(StepFailures.classify(new MaxIterationsExceededException(20)))
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TOOL_LIMIT,
                        "the model kept calling tools past the loop's limit"));
        assertThat(StepFailures.classify(new EmptyLlmResponseException()))
                .isEqualTo(new StepFailure.Semantic(ReasonCode.EMPTY_OUTPUT, "the model returned nothing"));
        assertThat(StepFailures.classify(new GuardRailViolationException("TokenBudgetGuardRail", "too long",
                ValidationSeverity.CRITICAL)))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET, "the prompt is larger than the model takes"));
        assertThat(StepFailures.classify(new GuardRailViolationException("SpendGuardRail", "design-model has used up its cost-budget",
                ValidationSeverity.CRITICAL)))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.BUDGET, "every model the role may use has used up a spend budget"));
        assertThat(StepFailures.classify(new GuardRailViolationException("ToxicityGuardRail", "secret requirement text",
                ValidationSeverity.CRITICAL)))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.UNEXPECTED, "guard ToxicityGuardRail refused the call"));
    }

    @Test
    void aFailureTheStepDecidedKeepsItsClass() {
        StepFailure truncated = new StepFailure.Semantic("output-truncated", "the reply hit max_tokens");
        StepFailedException decided = new StepFailedException(truncated);

        assertThat(StepFailures.classify(new IllegalStateException("wrapped", decided))).isEqualTo(truncated);
        assertThat(decided).hasMessage("output-truncated: the reply hit max_tokens").hasNoCause();
        assertThat(decided.failure()).isSameAs(truncated);
    }

    @Test
    void anthropicStatusesDecideTheClass() {
        JsonValue body = JsonValue.from(Map.of("error", Map.of("message", "secret requirement text")));

        assertThat(StepFailures.classify(new RateLimitException.Builder().headers(HEADERS).body(body).build()))
                .isEqualTo(new StepFailure.Transient(ReasonCode.RATE_LIMITED, "HTTP 429 from anthropic"));
        assertThat(StepFailures.classify(status(529, body))).isInstanceOf(StepFailure.Transient.class);
        assertThat(StepFailures.classify(status(413, body)).reason()).isEqualTo(ReasonCode.CONTEXT_BUDGET.code());
        assertThat(StepFailures.classify(new UnauthorizedException.Builder().headers(HEADERS).body(body).build()))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.UNAUTHORIZED, "HTTP 401 from anthropic"));
        assertThat(StepFailures.classify(new AnthropicIoException("socket closed")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE, "anthropic could not be reached"));
        assertThat(StepFailures.classify(new AnthropicRetryableException("retries exhausted")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE, "anthropic could not be reached"));
    }

    @Test
    void aReachedSpendLimitIsItsOwnFailureWhicheverWayTheProviderSaysIt() {
        StepFailure tierCap = StepFailures.classify(new RateLimitException.Builder().headers(HEADERS)
                .body(anthropicError("rate_limit_error", "enforced_spend_limit_reached: secret requirement text"))
                .build());
        StepFailure billing = StepFailures.classify(status(402, anthropicError("billing_error", "secret")));
        StepFailure console = StepFailures.classify(new BadRequestException.Builder().headers(HEADERS)
                .body(anthropicError("invalid_request_error", "You have reached your specified API usage limits."))
                .build());
        StepFailure badRequest = StepFailures.classify(new BadRequestException.Builder().headers(HEADERS)
                .body(anthropicError("invalid_request_error", "max_tokens: too large")).build());
        StepFailure busy = StepFailures.classify(status(503, anthropicError("overloaded_error", "usage limits")));
        StepFailure noQuota = StepFailures.classify(openAiRateLimit("insufficient_quota", "requests"));

        assertThat(tierCap).isEqualTo(new StepFailure.Fatal(ReasonCode.SPEND_LIMIT,
                "HTTP 429 from anthropic: the account's spend limit is reached"));
        assertThat(billing.reason()).isEqualTo(ReasonCode.SPEND_LIMIT.code());
        assertThat(console.reason()).isEqualTo(ReasonCode.SPEND_LIMIT.code());
        assertThat(badRequest.reason()).isEqualTo(ReasonCode.BAD_REQUEST.code());
        assertThat(busy.reason()).as("only a 429 or a 400 is read for a spend limit")
                .isEqualTo(ReasonCode.PROVIDER_UNAVAILABLE.code());
        assertThat(noQuota).isEqualTo(new StepFailure.Fatal(ReasonCode.SPEND_LIMIT,
                "HTTP 429 from openai: the account's spend limit is reached"));
        assertThat(List.of(tierCap, billing, console, noQuota)).extracting(StepFailure::detail)
                .noneMatch(detail -> detail.contains("secret") || detail.contains("usage limits"));
    }

    @Test
    void openAiSpendAndCreditLimitsAreSpendLimitsWhetherTheCodeOrTheTypeSaysSo() {
        assertThat(List.of("organization_spend_limit_exceeded", "project_spend_limit_exceeded",
                "organization_usage_limit_exceeded", "credit_balance_exhausted"))
                .extracting(code -> StepFailures.classify(openAiRateLimit(code, "requests")).reason())
                .containsOnly(ReasonCode.SPEND_LIMIT.code());
        assertThat(StepFailures.classify(openAiRateLimit(null, "insufficient_quota")).reason())
                .isEqualTo(ReasonCode.SPEND_LIMIT.code());
        assertThat(StepFailures.classify(openAiRateLimit("rate_limit_exceeded", "requests")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.RATE_LIMITED, "HTTP 429 from openai"));
        assertThat(StepFailures.classify(new OpenAIIoException("socket closed")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE, "openai could not be reached"));
        assertThat(StepFailures.classify(new OpenAIRetryableException("retries exhausted")).reason())
                .isEqualTo(ReasonCode.PROVIDER_UNREACHABLE.code());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            400 - {"error":"request (5000 tokens) exceeds the available context size (4096 tokens)"} | fatal     | context-budget
            404 - {"error":"model 'qwen3:4b' not found"}                                              | fatal     | not-found
            429 - slow down                                                                           | transient | rate-limited
            400 - {"error":"invalid options"}                                                         | fatal     | bad-request
            HTTP 404 - {"error":"model 'qwen3:4b' not found"}                                         | fatal     | not-found
            HTTP 401 - {"error":"unauthorized"}                                                       | fatal     | unauthorized
            HTTP 429 - slow down                                                                      | transient | rate-limited
            """)
    void aSpringAiRejectionIsReadByItsLeadingStatus(String message, String kind, String reason) {
        StepFailure failure = StepFailures.classify(new NonTransientAiException(message));

        assertThat(failure.kind()).isEqualTo(kind);
        assertThat(failure.reason()).isEqualTo(reason);
        assertThat(failure.detail()).doesNotContain("qwen3").doesNotContain("options");
    }

    @Test
    void aSpringAiFailureWithoutAStatusFallsBackOnItsKind() {
        assertThat(StepFailures.classify(new TransientAiException("503 - busy")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNAVAILABLE, "HTTP 503 from the provider"));
        assertThat(StepFailures.classify(new TransientAiException("overloaded")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNAVAILABLE, "the provider failed the call"));
        assertThat(StepFailures.classify(new NonTransientAiException(null)))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.REJECTED, "the provider refused the call"));
    }

    @Test
    void aRestClientFailureIsReadByItsStatusAndAFullContextByItsBody() {
        HttpClientErrorException contextFull = HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "Bad Request",
                new HttpHeaders(), "request exceeds the available context size".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);

        assertThat(StepFailures.classify(contextFull)).isEqualTo(new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET,
                "HTTP 400 from the provider: the request does not fit the context window"));
        assertThat(StepFailures.classify(new IllegalStateException("retries exhausted",
                new ResourceAccessException("I/O error", new ConnectException("refused")))))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE,
                        "the provider could not be reached"));
    }

    @Test
    void lowLevelFailuresAreClassedByWhatWentWrong() {
        StepFailure timedOut = new StepFailure.Transient(ReasonCode.TIMEOUT, "the call timed out");
        Throwable badJson = catchThrowable(() -> JsonMapper.builder().build().readTree("{not json"));

        assertThat(StepFailures.classify(badJson))
                .isEqualTo(new StepFailure.Semantic(ReasonCode.UNPARSEABLE, "the reply did not parse"));
        assertThat(StepFailures.classify(new HttpTimeoutException("no reply"))).isEqualTo(timedOut);
        assertThat(StepFailures.classify(new TimeoutException("no reply"))).isEqualTo(timedOut);
        assertThat(StepFailures.classify(new IOException("connection reset")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.IO, "the call failed with IOException"));
        assertThat(StepFailures.classify(null))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.UNEXPECTED, "nothing was thrown"));
    }

    @Test
    void anythingElseIsFatalAndNamedOnlyByItsTypeAndTheSearchStopsAtItsDepth() {
        Throwable deep = new IOException("connection reset");
        for (int depth = 0; depth < StepFailures.MAX_DEPTH; depth++) {
            deep = new IllegalStateException("wrapped", deep);
        }

        assertThat(StepFailures.classify(new IllegalArgumentException("secret requirement text")))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.UNEXPECTED, "IllegalArgumentException"));
        assertThat(StepFailures.classify(deep))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.UNEXPECTED, "IllegalStateException"));
    }

    @Test
    void everyStatusHasItsClass() {
        assertThat(StepFailures.byStatus(408, "ollama", false))
                .isEqualTo(new StepFailure.Transient(ReasonCode.TIMEOUT, "HTTP 408 from ollama"));
        assertThat(StepFailures.byStatus(504, "ollama", false).reason()).isEqualTo(ReasonCode.TIMEOUT.code());
        assertThat(List.of(409, 425, 500, 502)).extracting(code -> StepFailures.byStatus(code, "ollama", false).reason())
                .containsOnly(ReasonCode.PROVIDER_UNAVAILABLE.code());
        assertThat(StepFailures.byStatus(403, "ollama", false).reason()).isEqualTo(ReasonCode.UNAUTHORIZED.code());
        assertThat(StepFailures.byStatus(422, "ollama", false).reason()).isEqualTo(ReasonCode.BAD_REQUEST.code());
        assertThat(StepFailures.byStatus(418, "ollama", false))
                .isEqualTo(new StepFailure.Fatal("http-418", "HTTP 418 from ollama"));
        assertThat(StepFailures.byStatus(200, "ollama", true).reason()).isEqualTo(ReasonCode.CONTEXT_BUDGET.code());
    }

    private static UnexpectedStatusCodeException status(int code, JsonValue body) {
        return new UnexpectedStatusCodeException.Builder().statusCode(code).headers(HEADERS).body(body).build();
    }

    private static JsonValue anthropicError(String type, String message) {
        return JsonValue.from(Map.of("type", "error", "error", Map.of("type", type, "message", message)));
    }

    private static com.openai.errors.RateLimitException openAiRateLimit(String code, String type) {
        return com.openai.errors.RateLimitException.builder()
                .headers(com.openai.core.http.Headers.builder().build())
                .error(ErrorObject.builder().code(Optional.ofNullable(code)).message("secret requirement text")
                        .param(Optional.empty()).type(type).build())
                .build();
    }

    record Named(@NotBlank String name) {
    }
}
