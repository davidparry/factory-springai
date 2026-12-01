package com.davidparry.factory.config;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.ai.retry.autoconfigure.SpringAiRetryAutoConfiguration;
import org.springframework.ai.retry.autoconfigure.SpringAiRetryProperties;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryListener;
import org.springframework.core.retry.RetryTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * StepRunner checks {@code factory.runs.step-deadline} only between attempts, so one model call,
 * with every retry its provider layer makes underneath it, has to fit inside that deadline.
 */
class RetryBudgetTest {

    /**
     * The longest pause either SDK computes between its own retries. Anthropic's SDK also waits out
     * any Retry-After the server sends, however long, which no setting here can bound.
     */
    private static final Duration SDK_MAX_BACKOFF = Duration.ofSeconds(8);

    private static Binder yaml;

    @BeforeAll
    static void loadApplicationYaml() throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader().load("application.yml",
                new ClassPathResource("application.yml"));
        yaml = new Binder(ConfigurationPropertySources.from(sources));
    }

    @Test
    void maxAttemptsCountsTheRetriesAfterTheFirstCall() {
        SpringAiRetryProperties retry = retryProperties();
        retry.getBackoff().setInitialInterval(Duration.ofMillis(1));
        retry.getBackoff().setMaxInterval(Duration.ofMillis(1));
        RetryTemplate template = new SpringAiRetryAutoConfiguration().retryTemplate(retry);
        template.setRetryListener(new RetryListener() {
        });
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> template.execute(() -> {
            calls.incrementAndGet();
            throw new TransientAiException("ollama is down");
        })).isInstanceOf(RetryException.class);

        assertThat(calls).hasValue(retry.getMaxAttempts() + 1);
    }

    @Test
    void everyOllamaCallAndItsBackoffFitInsideTheStepDeadline() {
        SpringAiRetryProperties retry = retryProperties();
        Duration perCall = duration("spring.http.clients.connect-timeout")
                .plus(duration("spring.http.clients.read-timeout"));
        Duration backoff = Duration.ZERO;
        Duration pause = retry.getBackoff().getInitialInterval();
        for (int n = 0; n < retry.getMaxAttempts(); n++) {
            backoff = backoff.plus(min(pause, retry.getBackoff().getMaxInterval()));
            pause = pause.multipliedBy(retry.getBackoff().getMultiplier());
        }

        assertThat(perCall.multipliedBy(retry.getMaxAttempts() + 1L).plus(backoff)).isLessThan(stepDeadline());
    }

    @Test
    void everySdkCallAndItsBackoffFitInsideTheStepDeadline() {
        for (String provider : List.of("openai", "anthropic")) {
            int retries = yaml.bind("spring.ai." + provider + ".max-retries", Integer.class).get();
            Duration worst = duration("spring.ai." + provider + ".timeout").multipliedBy(retries + 1L)
                    .plus(SDK_MAX_BACKOFF.multipliedBy(retries));

            assertThat(worst).as(provider).isLessThan(stepDeadline());
        }
    }

    private static SpringAiRetryProperties retryProperties() {
        return yaml.bind("spring.ai.retry", SpringAiRetryProperties.class).get();
    }

    private static Duration stepDeadline() {
        return yaml.bind("factory.runs", RunProperties.class).get().toRetryPolicy().stepDeadline();
    }

    private static Duration duration(String key) {
        return yaml.bind(key, Duration.class).get();
    }

    private static Duration min(Duration a, Duration b) {
        return a.compareTo(b) <= 0 ? a : b;
    }
}
