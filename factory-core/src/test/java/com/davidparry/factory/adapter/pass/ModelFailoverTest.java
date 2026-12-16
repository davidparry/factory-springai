package com.davidparry.factory.adapter.pass;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;

import static com.davidparry.factory.testsupport.PassReplies.application;
import static com.davidparry.factory.testsupport.PassReplies.DRAFT;
import static com.davidparry.factory.testsupport.PassReplies.PLAN;
import static com.davidparry.factory.testsupport.PassReplies.READY;
import static com.davidparry.factory.testsupport.PassReplies.REPORT;
import static com.davidparry.factory.testsupport.PassReplies.REQUIREMENTS;
import static com.davidparry.factory.testsupport.PassReplies.RISKS;
import static com.davidparry.factory.testsupport.PassReplies.technical;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * A model that refuses the key cools down, and with a fallback in its role the step's retry goes to
 * the fallback instead of failing the run. The design role here has one, on the OpenAI script.
 */
@ScriptedFactoryTest
@TestPropertySource(properties = { "factory.models.design.fallbacks[0].provider=openai",
        "factory.models.design.fallbacks[0].model=fallback-model" })
@Import(ModelFailoverTest.Clocks.class)
class ModelFailoverTest {

    private static final NonTransientAiException REFUSED_KEY = new NonTransientAiException("401 - unauthorized");

    @Autowired
    Runs runs;

    @Autowired
    ScriptedModels.Scripts scripts;

    @Autowired
    MutableClock clock;

    @AfterEach
    void endTheCooldownsAndForgetTheScripts() {
        this.clock.advance(Duration.ofDays(1));
        this.scripts.reset();
    }

    @Test
    void aRefusedKeySendsTheRetryToTheRolesNextModel() {
        decision().respondsWith(READY).respondsWith(REPORT);
        design().fails(REFUSED_KEY);
        fallback().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());
        WorkId work = work();

        RunState state = this.runs.start(RunRequest.of(work).at(application()), REQUIREMENTS).state();

        assertThat(state.status()).as(state.reason()).isEqualTo(RunStatus.COMPLETED);
        assertThat(attempts(work)).filteredOn(attempt -> attempt.step().equals("design.components#1"))
                .extracting(StepAttempt::failureKind, StepAttempt::reason, StepAttempt::model)
                .containsExactly(tuple("fatal", "unauthorized", "design-model"), tuple(null, null, "fallback-model"));
        assertThat(design().callCount()).isEqualTo(1);
    }

    @Test
    void theNextRunGoesStraightToTheFallbackWhileTheModelCools() {
        decision().respondsWith(READY).respondsWith(REPORT).respondsWith(READY).respondsWith(REPORT);
        design().fails(REFUSED_KEY);
        fallback().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical())
                .respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());
        this.runs.start(RunRequest.of(work()).at(application()), REQUIREMENTS);
        WorkId next = work();

        RunState state = this.runs.start(RunRequest.of(next).at(application()), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(attempts(next)).filteredOn(attempt -> attempt.agent().startsWith("design."))
                .extracting(StepAttempt::model).containsOnly("fallback-model");
        assertThat(design().callCount()).isEqualTo(1);
    }

    @Test
    void aRefusedKeyOnTheRolesLastModelFailsTheRun() {
        decision().respondsWith(READY);
        design().fails(REFUSED_KEY);
        fallback().fails(REFUSED_KEY);
        WorkId work = work();

        RunState state = this.runs.start(RunRequest.of(work), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.FAILED);
        assertThat(state.reason()).isEqualTo("unauthorized");
        assertThat(attempts(work)).filteredOn(attempt -> !attempt.succeeded()).hasSize(2);
    }

    List<StepAttempt> attempts(WorkId work) {
        return this.runs.board(work).orElseThrow().stream().filter(StepAttempt.class::isInstance)
                .map(StepAttempt.class::cast).toList();
    }

    ScriptedChatModel decision() {
        return this.scripts.of(ModelProvider.OLLAMA);
    }

    ScriptedChatModel design() {
        return this.scripts.of(ModelProvider.ANTHROPIC);
    }

    ScriptedChatModel fallback() {
        return this.scripts.of(ModelProvider.OPENAI);
    }

    /** A clock the tests move a day on, so no cooldown outlives the test that caused it. */
    @TestConfiguration(proxyBeanMethods = false)
    static class Clocks {

        @Bean
        @Primary
        MutableClock movableClock() {
            return new MutableClock(Instant.parse("2026-12-01T09:00:00Z"));
        }
    }
}
