package com.davidparry.factory.config;

import java.io.IOException;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

import com.embabel.agent.api.annotation.support.ActionQosPropertyProvider;
import com.embabel.agent.api.annotation.support.DefaultActionQosProvider;
import com.embabel.agent.core.ActionQos;
import com.embabel.agent.spi.config.spring.AgentPlatformProperties;

import com.davidparry.factory.adapter.pass.FactoryPass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The two steps that ask a model retry as Embabel's action retry, which Embabel reads from
 * {@code factory.runs.retry}: {@code max-attempts} counts every try, and every try of a step, each
 * as long as Embabel lets a model call run, fits with its pauses inside the run's
 * {@code max-duration}.
 */
class RetryBudgetTest {

    private static final StandardEnvironment environment = new StandardEnvironment();

    @BeforeAll
    static void loadApplicationYaml() throws IOException {
        new YamlPropertySourceLoader().load("application.yml", new ClassPathResource("application.yml"))
                .forEach(environment.getPropertySources()::addLast);
    }

    @Test
    void theStepsThatAskAModelRetryAsFactoryRunsRetrySays() {
        ActionQos judge = qos("judge");

        assertThat(judge.getMaxAttempts()).isEqualTo(3);
        assertThat(judge.getBackoffMillis()).isEqualTo(1000);
        assertThat(judge.getBackoffMultiplier()).isEqualTo(2.0);
        assertThat(judge.getBackoffMaxInterval()).isEqualTo(8000);
        assertThat(qos("design")).isEqualTo(judge);
    }

    @Test
    void maxAttemptsCountsEveryTry() {
        ActionQos judge = qos("judge");
        ActionQos quick = judge.copy(judge.getMaxAttempts(), 1, 2.0, 2, judge.getPropertyPrefix(), judge.getIdempotent(),
                judge.getDelayPolicy());
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> quick.retryTemplate("judge").execute(context -> {
            calls.incrementAndGet();
            throw new TransientAiException("ollama is down");
        })).isInstanceOf(TransientAiException.class);

        assertThat(calls).hasValue(judge.getMaxAttempts());
    }

    @Test
    void everyTryOfAStepAndItsPausesFitInsideTheRunsDuration() {
        ActionQos qos = qos("design");
        Binder binder = Binder.get(environment);
        Duration perTry = binder.bind("embabel.agent.platform.llm-operations.prompts.default-timeout", Duration.class)
                .get();
        Duration perRequest = binder.bind("spring.http.clients.connect-timeout", Duration.class).get()
                .plus(binder.bind("spring.http.clients.read-timeout", Duration.class).get());
        Duration pauses = Duration.ZERO;
        double pause = qos.getBackoffMillis();
        for (int tried = 1; tried < qos.getMaxAttempts(); tried++) {
            pauses = pauses.plusMillis((long) Math.min(pause, qos.getBackoffMaxInterval()));
            pause *= qos.getBackoffMultiplier();
        }
        Duration maxDuration = binder.bind("factory.runs", RunProperties.class).get().maxDuration();

        assertThat(perRequest).as("one Ollama request, inside the model call Embabel times").isLessThan(perTry);
        assertThat(perTry.multipliedBy(qos.getMaxAttempts()).plus(pauses)).isLessThan(maxDuration);
    }

    /** What Embabel gives the action {@code name} of the factory pass, as it does when it deploys the agent. */
    private static ActionQos qos(String name) {
        Method action = Arrays.stream(FactoryPass.class.getMethods())
                .filter(method -> method.getName().equals(name))
                .findFirst()
                .orElseThrow();
        return new DefaultActionQosProvider(new AgentPlatformProperties.ActionQosProperties(),
                new ActionQosPropertyProvider(environment)).provideActionQos(action, new FactoryPass());
    }
}
