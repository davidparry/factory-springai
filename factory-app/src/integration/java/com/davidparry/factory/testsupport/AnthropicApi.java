package com.davidparry.factory.testsupport;

import java.time.Duration;

import com.anthropic.client.AnthropicClient;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import org.opentest4j.TestAbortedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Anthropic's API as this application reaches it, for the opt-in smoke test.
 *
 * <p>Asks the free Models API with the application's own client, so the key and base URL are the
 * ones the paid call will use. A rejected key or an unknown model fails, with what fixes it. An
 * outage aborts the test instead: nothing here could fix it, and nothing has been spent. Provider
 * error bodies are never quoted, only status codes.
 */
public final class AnthropicApi {

    private static final Logger log = LoggerFactory.getLogger(AnthropicApi.class);

    private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(10);

    private final AnthropicClient client;

    public AnthropicApi(AnthropicClient client) {
        this.client = client.withOptions(options -> options.maxRetries(0).timeout(PROBE_TIMEOUT));
    }

    public void requireUp(String model) {
        try {
            this.client.models().retrieve(model);
        }
        catch (AnthropicIoException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            throw notUp("no answer (" + cause.getClass().getSimpleName() + ")");
        }
        catch (AnthropicServiceException ex) {
            int status = ex.statusCode();
            if (status == 401 || status == 403) {
                throw new IllegalStateException(
                        "Anthropic refused ANTHROPIC_API_KEY (HTTP %d). Check the key.".formatted(status));
            }
            if (status == 404) {
                throw new IllegalStateException(
                        "Anthropic has no model '%s'. Check factory.models.design.model.".formatted(model));
            }
            if (status == 408 || status == 429 || status >= 500) {
                throw notUp("HTTP " + status);
            }
            throw new IllegalStateException("Anthropic answered HTTP %d to the Models API".formatted(status));
        }
    }

    private static TestAbortedException notUp(String reason) {
        String message = "Anthropic is not up: %s. Skipped before anything was spent; try again later."
                .formatted(reason);
        log.warn(message);
        return new TestAbortedException(message);
    }
}
