package com.davidparry.factory.adapter.pass;

import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;

import static com.davidparry.factory.testsupport.PassReplies.DRAFT;
import static com.davidparry.factory.testsupport.PassReplies.READY;
import static com.davidparry.factory.testsupport.PassReplies.REQUIREMENTS;
import static com.davidparry.factory.testsupport.PassReplies.RISKS;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;

/** A run's budget: Embabel stops it at its action, token or cost limit and the run says which. */
@ScriptedFactoryTest
@TestPropertySource(properties = { "factory.runs.max-actions=5", "factory.runs.max-tokens=100000",
        "factory.runs.max-cost=0.01" })
class RunLimitsTest {

    @Autowired
    Runs runs;

    @Autowired
    ScriptedModels.Scripts scripts;

    @Autowired
    MeterRegistry registry;

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void aRunStopsAtItsActionLimit() {
        decision().respondsWith(READY);
        design().respondsWith(DRAFT).respondsWith(RISKS);

        RunState state = this.runs.start(RunRequest.of(work()), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.TERMINATED);
        assertThat(state.reason()).isEqualTo("step-limit");
        assertThat(state.step()).isEqualTo("design.risks#1");
    }

    @Test
    void aRunStopsOnceItHasUsedItsTokens() {
        decision().respondsWithUsage(READY, 150_000, 1_000);

        RunState state = this.runs.start(RunRequest.of(work()), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.TERMINATED);
        assertThat(state.reason()).isEqualTo("token-budget");
        assertThat(state.tokensSpent()).isEqualTo(151_000);
        assertThat(this.registry.find(AppMeters.GUARDRAIL_VIOLATION).tag("rule", "token-budget").counters())
                .as("the budget that stopped the run is named the way its state names it").isNotEmpty();
        assertThat(this.registry.find(AppMeters.RUN_STATUS).tag("status", "terminated").counters()).isNotEmpty();
    }

    @Test
    void aRunStopsOnceItHasSpentItsBudget() {
        decision().respondsWith(READY);
        design().respondsWithUsage(DRAFT, 1_000, 2_000);

        RunState state = this.runs.start(RunRequest.of(work()), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.TERMINATED);
        assertThat(state.reason()).isEqualTo("cost-budget");
        assertThat(state.step()).isEqualTo("design.components#1");
    }

    private ScriptedChatModel decision() {
        return this.scripts.of(ModelProvider.OLLAMA);
    }

    private ScriptedChatModel design() {
        return this.scripts.of(ModelProvider.ANTHROPIC);
    }
}
