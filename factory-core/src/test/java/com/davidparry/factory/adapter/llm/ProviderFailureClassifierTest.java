package com.davidparry.factory.adapter.llm;

import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeoutException;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicRetryableException;
import com.anthropic.errors.BadRequestException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.errors.UnexpectedStatusCodeException;
import com.fasterxml.jackson.core.JsonParseException;
import com.openai.errors.OpenAIIoException;
import com.openai.errors.OpenAIRetryableException;
import com.openai.errors.OpenAIServiceException;
import com.openai.models.ErrorObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.openai.responses.OpenAiResponsesException;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.OfflineProviders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProviderFailureClassifierTest {

    private final ProviderFailureClassifier classifier = OfflineProviders.classifier();

    @Test
    void anthropicStatusesDecideTheClass() {
        Headers headers = Headers.builder().build();
        JsonValue body = JsonValue.from(Map.of("error", Map.of("message", "secret requirement text")));

        StepFailure limited = this.classifier.classify(new RateLimitException.Builder().headers(headers).body(body).build());
        StepFailure overloaded = this.classifier.classify(
                new UnexpectedStatusCodeException.Builder().statusCode(529).headers(headers).body(body).build());
        StepFailure tooLarge = this.classifier.classify(
                new UnexpectedStatusCodeException.Builder().statusCode(413).headers(headers).body(body).build());
        StepFailure refused = this.classifier.classify(new UnauthorizedException.Builder().headers(headers).body(body).build());

        assertThat(limited).isEqualTo(new StepFailure.Transient("rate-limited", "HTTP 429 from Anthropic"));
        assertThat(overloaded).isInstanceOf(StepFailure.Transient.class);
        assertThat(tooLarge).isInstanceOf(StepFailure.Fatal.class).extracting(StepFailure::reason).isEqualTo("context-budget");
        assertThat(refused).isEqualTo(new StepFailure.Fatal("unauthorized", "HTTP 401 from Anthropic"));
        assertThat(this.classifier.classify(new AnthropicIoException("socket closed")))
                .isEqualTo(new StepFailure.Transient("provider-unreachable", "Anthropic could not be reached"));
        assertThat(this.classifier.classify(new AnthropicRetryableException("retries spent")))
                .isEqualTo(new StepFailure.Transient("provider-unreachable", "Anthropic could not be reached"));
    }

    @Test
    void anAnthropicErrorWhoseBodyCannotBeReadIsNoSpendLimit() {
        RateLimitException unreadable = mock(RateLimitException.class);
        when(unreadable.errorType()).thenThrow(new IllegalStateException("'type' is invalid"));

        assertThat(AnthropicSupport.spendLimited(unreadable)).isFalse();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            400 - {"error":"request (5000 tokens) exceeds the available context size (4096 tokens)"} | fatal     | context-budget
            404 - {"error":"model 'qwen3:4b-thinking-2507-q4_K_M' not found"}                                              | fatal     | not-found
            429 - slow down                                                                           | transient | rate-limited
            400 - {"error":"invalid options"}                                                         | fatal     | bad-request
            HTTP 404 - {"error":"model 'qwen3:4b-thinking-2507-q4_K_M' not found"}                                         | fatal     | not-found
            HTTP 401 - {"error":"unauthorized"}                                                       | fatal     | unauthorized
            HTTP 400 - {"error":"request (5000 tokens) exceeds the available context size (4096 tokens)"} | fatal | context-budget
            HTTP 429 - slow down                                                                      | transient | rate-limited
            """)
    void ollamaRejectionsAreReadByTheirLeadingStatus(String message, String kind, String reason) {
        StepFailure failure = this.classifier.classify(new NonTransientAiException(message));

        assertThat(failure.kind()).isEqualTo(kind);
        assertThat(failure.reason()).isEqualTo(reason);
        assertThat(failure.detail()).doesNotContain("qwen3").doesNotContain("options");
    }

    @Test
    void temporaryAndNetworkFailuresAreTransientEvenWhenWrapped() {
        assertThat(this.classifier.classify(new TransientAiException("503 - busy")))
                .isEqualTo(new StepFailure.Transient("provider-unavailable", "HTTP 503 from the provider"));
        assertThat(this.classifier.classify(new TransientAiException("HTTP 503 - busy")))
                .isEqualTo(new StepFailure.Transient("provider-unavailable", "HTTP 503 from the provider"));
        assertThat(this.classifier.classify(new IllegalStateException("retries exhausted",
                new ResourceAccessException("I/O error", new ConnectException("refused")))))
                .isEqualTo(new StepFailure.Transient("provider-unreachable", "the provider could not be reached"));
    }

    @Test
    void boardConflictsStepFailuresAndBadJsonKeepTheirMeaning() {
        StepFailure truncated = new StepFailure.Semantic("output-truncated", "the reply hit max_tokens");
        Throwable badJson = catchThrowable(() -> JsonMapper.builder().build().readTree("{not json"));

        assertThat(this.classifier.classify(new MemoryConflictException(new WorkId("w"), 1, 2)))
                .isInstanceOf(StepFailure.Conflict.class);
        assertThat(this.classifier.classify(new StepFailureException(truncated))).isEqualTo(truncated);
        assertThat(this.classifier.classify(badJson)).isEqualTo(new StepFailure.Semantic("unparseable", "the reply did not parse"));
    }

    @Test
    void anythingElseIsFatalAndNamedOnlyByItsType() {
        StepFailure failure = this.classifier.classify(new IllegalArgumentException("secret requirement text"));

        assertThat(failure).isEqualTo(new StepFailure.Fatal("unexpected", "IllegalArgumentException"));
    }

    @Test
    void aProvidersOwnErrorsAreReadOnlyThroughItsSupport() {
        ProviderFailureClassifier noProviders = new ProviderFailureClassifier(new Providers(List.of()));
        RateLimitException anthropic = new RateLimitException.Builder().headers(Headers.builder()
                .put("retry-after", "7").build()).body(JsonValue.from(Map.of())).build();
        HttpClientErrorException contextFull = HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "Bad Request",
                new HttpHeaders(), "request exceeds the available context size".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);

        assertThat(noProviders.classify(anthropic)).isEqualTo(new StepFailure.Fatal("unexpected", "RateLimitException"));
        assertThat(noProviders.retryAfter(anthropic)).isEmpty();
        assertThat(noProviders.classify(contextFull).reason()).isEqualTo("bad-request");
        assertThat(this.classifier.classify(contextFull)).isEqualTo(new StepFailure.Fatal("context-budget",
                "HTTP 400 from the provider: the request does not fit the context window"));
    }

    @Test
    void aReachedSpendLimitIsItsOwnFailureWhicheverWayTheProviderSaysIt() {
        Headers headers = Headers.builder().build();

        StepFailure tierCap = this.classifier.classify(new RateLimitException.Builder().headers(headers)
                .body(anthropicError("rate_limit_error", "enforced_spend_limit_reached: secret requirement text"))
                .build());
        StepFailure billing = this.classifier.classify(new UnexpectedStatusCodeException.Builder().statusCode(402)
                .headers(headers).body(anthropicError("billing_error", "secret requirement text")).build());
        StepFailure console = this.classifier.classify(new BadRequestException.Builder().headers(headers)
                .body(anthropicError("invalid_request_error", "You have reached your specified API usage limits."))
                .build());
        StepFailure badRequest = this.classifier.classify(new BadRequestException.Builder().headers(headers)
                .body(anthropicError("invalid_request_error", "max_tokens: too large")).build());
        StepFailure noQuota = this.classifier.classify(openAiRateLimit("insufficient_quota", Map.of()));
        StepFailure openAiBusy = this.classifier.classify(openAiRateLimit("rate_limit_exceeded", Map.of()));

        assertThat(tierCap).isEqualTo(new StepFailure.Fatal("spend-limit",
                "HTTP 429 from Anthropic: the account's spend limit is reached"));
        assertThat(billing.reason()).isEqualTo("spend-limit");
        assertThat(console.reason()).isEqualTo("spend-limit");
        assertThat(badRequest.reason()).isEqualTo("bad-request");
        assertThat(noQuota).isEqualTo(new StepFailure.Fatal("spend-limit",
                "HTTP 429 from OpenAI: the account's spend limit is reached"));
        assertThat(openAiBusy.reason()).isEqualTo("rate-limited");
        assertThat(List.of(tierCap, billing, console, noQuota)).extracting(StepFailure::detail)
                .noneMatch(detail -> detail.contains("secret") || detail.contains("usage limits"));
    }

    @Test
    void openAiSpendAndCreditLimitsAreSpendLimitsWhetherTheCodeOrTheTypeSaysSo() {
        assertThat(List.of("organization_spend_limit_exceeded", "project_spend_limit_exceeded",
                "organization_usage_limit_exceeded", "credit_balance_exhausted"))
                .extracting(code -> this.classifier.classify(openAiRateLimit(code, Map.of())).reason())
                .containsOnly("spend-limit");
        assertThat(this.classifier.classify(openAiRateLimit(null, "insufficient_quota", Map.of())).reason())
                .as("out of credit, said only by the type").isEqualTo("spend-limit");
        assertThat(this.classifier.classify(openAiRateLimit(null, "requests", Map.of())).reason())
                .isEqualTo("rate-limited");
    }

    @Test
    void openAiThatCannotBeReachedIsWorthAnotherTry() {
        StepFailure unreachable = new StepFailure.Transient("provider-unreachable", "OpenAI could not be reached");

        assertThat(this.classifier.classify(new OpenAIIoException("socket closed"))).isEqualTo(unreachable);
        assertThat(this.classifier.classify(new OpenAIRetryableException("retries spent"))).isEqualTo(unreachable);
    }

    @Test
    void aFailedOpenAiResponseKeepsTheCodeAndDropsTheMessage() {
        StepFailure coded = this.classifier.classify(new OpenAiResponsesException("server_error",
                "secret requirement text"));
        StepFailure unsafe = this.classifier.classify(new OpenAiResponsesException("not a code",
                "secret requirement text"));
        StepFailure blank = this.classifier.classify(new OpenAiResponsesException(null, "secret requirement text"));

        assertThat(coded).isEqualTo(new StepFailure.Fatal(ReasonCode.UNEXPECTED, "OpenAI response failed: server_error"));
        assertThat(unsafe.detail()).isEqualTo("OpenAI response failed");
        assertThat(blank.detail()).isEqualTo("OpenAI response failed");
        assertThat(List.of(coded, unsafe, blank)).extracting(StepFailure::detail)
                .noneMatch(detail -> detail.contains("secret"));
    }

    @Test
    void anOpenAiErrorWhoseBodyCannotBeReadIsNoSpendLimit() {
        OpenAIServiceException unreadable = mock(OpenAIServiceException.class);
        when(unreadable.statusCode()).thenReturn(429);
        when(unreadable.code()).thenThrow(new IllegalStateException("'code' is invalid"));
        OpenAIServiceException refused = mock(OpenAIServiceException.class);
        when(refused.statusCode()).thenReturn(400);

        assertThat(OpenAiSupport.spendLimited(unreadable)).isFalse();
        assertThat(OpenAiSupport.spendLimited(refused)).as("only a 429 is a spend limit").isFalse();
    }

    @Test
    void retryAfterIsTheWaitTheProviderAskedForWhereverItIsFound() {
        JsonValue body = JsonValue.from(Map.of());
        Headers asked = Headers.builder().put("retry-after", "7").build();
        Headers resets = Headers.builder()
                .put("anthropic-ratelimit-requests-reset", Instant.now().plusSeconds(5).toString())
                .put("anthropic-ratelimit-tokens-reset", Instant.now().plusSeconds(30).toString())
                .build();
        HttpHeaders ollama = new HttpHeaders();
        ollama.add(HttpHeaders.RETRY_AFTER, "3");

        assertThat(this.classifier.retryAfter(new IllegalStateException("retries exhausted",
                new RateLimitException.Builder().headers(asked).body(body).build()))).contains(Duration.ofSeconds(7));
        assertThat(this.classifier.retryAfter(new RateLimitException.Builder().headers(resets).body(body)
                .build())).as("the later of the two resets").get()
                .satisfies(wait -> assertThat(wait).isBetween(Duration.ofSeconds(20), Duration.ofSeconds(31)));
        assertThat(this.classifier.retryAfter(openAiRateLimit("rate_limit_exceeded",
                Map.of("retry-after-ms", "1500", "retry-after", "9")))).contains(Duration.ofMillis(1500));
        assertThat(this.classifier.retryAfter(openAiRateLimit("rate_limit_exceeded", Map.of("retry-after", "9"))))
                .as("seconds when no milliseconds are given").contains(Duration.ofSeconds(9));
        assertThat(this.classifier.retryAfter(HttpClientErrorException.create(HttpStatus.TOO_MANY_REQUESTS,
                "Too Many Requests", ollama, new byte[0], null))).contains(Duration.ofSeconds(3));
        assertThat(this.classifier.retryAfter(new RateLimitException.Builder()
                .headers(Headers.builder().put("retry-after", "Wed, 21 Oct 2026 07:28:00 GMT").build()).body(body)
                .build())).as("an HTTP date leaves the plain cooldown").isEmpty();
        assertThat(this.classifier.retryAfter(new IllegalStateException("no response"))).isEmpty();
        assertThat(this.classifier.retryAfter(HttpClientErrorException.create(HttpStatus.TOO_MANY_REQUESTS,
                "Too Many Requests", new HttpHeaders(), new byte[0], null))).as("no Retry-After header").isEmpty();
    }

    @Test
    void aWaitThatIsNotAPositiveNumberIsIgnored() {
        assertThat(ProviderFailureClassifier.firstWait(List.of("0"), false)).isEmpty();
        assertThat(ProviderFailureClassifier.firstWait(List.of("-2"), false)).isEmpty();
        assertThat(ProviderFailureClassifier.firstWait(List.of("NaN"), false)).isEmpty();
        assertThat(ProviderFailureClassifier.firstWait(List.of("Infinity"), true)).isEmpty();
        assertThat(ProviderFailureClassifier.firstWait(null, false)).isEmpty();
    }

    @Test
    void theFactorysOwnRefusalsKeepTheirClass() {
        ModelLimitsException limits = new ModelLimitsException(ModelRole.DECISION, "qwen3:4b",
                "serves fewer tokens than its profile says");

        assertThat(limits.role()).isEqualTo(ModelRole.DECISION);
        assertThat(limits.model()).isEqualTo("qwen3:4b");
        assertThat(this.classifier.classify(new IllegalStateException("wrapped", limits))).isEqualTo(
                new StepFailure.Fatal(ReasonCode.MODEL_LIMITS, "the model's limits do not allow this call"));
        assertThat(this.classifier.classify(new ToolCallLimitExceededException("board", 5, null))).isEqualTo(
                new StepFailure.Semantic(ReasonCode.TOOL_LIMIT, "the model kept calling tools past the limit"));
    }

    @Test
    void lowLevelFailuresAreClassedByWhatWentWrong() {
        StepFailure timedOut = new StepFailure.Transient(ReasonCode.TIMEOUT, "the call timed out");

        assertThat(this.classifier.classify(new JsonParseException(null, "unexpected token")))
                .isEqualTo(new StepFailure.Semantic(ReasonCode.UNPARSEABLE, "the reply did not parse"));
        assertThat(this.classifier.classify(new HttpTimeoutException("no reply"))).isEqualTo(timedOut);
        assertThat(this.classifier.classify(new TimeoutException("no reply"))).isEqualTo(timedOut);
        assertThat(this.classifier.classify(new IOException("connection reset")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.IO, "the call failed with IOException"));
        assertThat(this.classifier.classify(null))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.UNEXPECTED, "nothing was thrown"));
    }

    @Test
    void aSpringAiFailureWithoutAStatusFallsBackOnItsKind() {
        assertThat(this.classifier.classify(new TransientAiException("overloaded")))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNAVAILABLE, "the provider failed the call"));
        assertThat(this.classifier.classify(new NonTransientAiException(null)))
                .isEqualTo(new StepFailure.Fatal(ReasonCode.REJECTED, "the provider refused the call"));
    }

    @Test
    void timeoutsAndUnlistedStatusesHaveTheirOwnReasons() {
        assertThat(ProviderFailureClassifier.byStatus(408, "Ollama", false))
                .isEqualTo(new StepFailure.Transient(ReasonCode.TIMEOUT, "HTTP 408 from Ollama"));
        assertThat(ProviderFailureClassifier.byStatus(504, "Ollama", false))
                .isEqualTo(new StepFailure.Transient(ReasonCode.TIMEOUT, "HTTP 504 from Ollama"));
        assertThat(ProviderFailureClassifier.byStatus(418, "Ollama", false))
                .isEqualTo(new StepFailure.Fatal("http-418", "HTTP 418 from Ollama"));
        assertThat(ProviderFailureClassifier.byStatus(409, "Ollama", false))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNAVAILABLE, "HTTP 409 from Ollama"));
        assertThat(ProviderFailureClassifier.byStatus(425, "Ollama", false))
                .isEqualTo(new StepFailure.Transient(ReasonCode.PROVIDER_UNAVAILABLE, "HTTP 425 from Ollama"));
    }

    @Test
    void aCauseChainIsReadOnlyToItsDepthLimitAndAResponseMayHaveNoHeaders() {
        Throwable deep = HttpClientErrorException.create(HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests",
                new HttpHeaders(), new byte[0], null);
        for (int i = 0; i < ProviderFailureClassifier.MAX_DEPTH; i++) {
            deep = new IllegalStateException("wrapped", deep);
        }
        RestClientResponseException headless = new RestClientResponseException("unavailable",
                HttpStatusCode.valueOf(503), "Service Unavailable", null, null, null);

        assertThat(this.classifier.classify(deep).is(ReasonCode.UNEXPECTED)).isTrue();
        assertThat(this.classifier.retryAfter(deep)).isEmpty();
        assertThat(this.classifier.retryAfter(headless)).isEmpty();
        assertThat(this.classifier.classify(headless).is(ReasonCode.PROVIDER_UNAVAILABLE)).isTrue();
    }

    private static JsonValue anthropicError(String type, String message) {
        return JsonValue.from(Map.of("type", "error", "error", Map.of("type", type, "message", message)));
    }

    private static com.openai.errors.RateLimitException openAiRateLimit(String code, Map<String, String> headers) {
        return openAiRateLimit(code, "requests", headers);
    }

    private static com.openai.errors.RateLimitException openAiRateLimit(String code, String type,
            Map<String, String> headers) {
        com.openai.core.http.Headers.Builder built = com.openai.core.http.Headers.builder();
        headers.forEach(built::put);
        return com.openai.errors.RateLimitException.builder()
                .headers(built.build())
                .error(ErrorObject.builder().code(Optional.ofNullable(code)).message("secret requirement text")
                        .param(Optional.empty()).type(type).build())
                .build();
    }
}
