package com.davidparry.factory.adapter.pass;

import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

import com.davidparry.factory.adapter.llm.FactoryRoleResolver;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.SpendGuardRail;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;
import com.embabel.agent.test.unit.FakeOperationContext;
import com.embabel.common.core.validation.ValidationResult;
import com.embabel.common.core.validation.ValidationSeverity;

import static com.davidparry.factory.testsupport.PassReplies.DRAFT;
import static com.davidparry.factory.testsupport.PassReplies.READY;
import static com.davidparry.factory.testsupport.PassReplies.REQUIREMENTS;
import static com.davidparry.factory.testsupport.PassReplies.RISKS;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A spend budget on a role's only model: the call that crosses it is paid for, and Embabel's
 * guardrail refuses the one after it before it is sent.
 */
@ScriptedFactoryTest
@TestPropertySource(properties = "factory.models.token-budgets.[design-model].per-day=1000")
class SpendBudgetTest {

    @Autowired
    Runs runs;

    @Autowired
    ScriptedModels.Scripts scripts;

    @Autowired
    FactoryRoleResolver resolver;

    @Autowired
    MeterRegistry registry;

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void theCallAfterTheOneThatCrossesTheBudgetIsRefusedBeforeItIsSent() {
        SpendGuardRail guard = new SpendGuardRail(this.resolver, AgentId.DESIGN_RISKS.value());
        assertThat(guard.validate("", FakeOperationContext.create()).isValid()).isTrue();
        decision().respondsWith(READY);
        design().respondsWithUsage(DRAFT, 900, 200).respondsWith(RISKS);

        RunState state = this.runs.start(RunRequest.of(work()), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.FAILED);
        assertThat(state.reason()).isEqualTo(ReasonCode.BUDGET.code());
        assertThat(state.step()).isEqualTo("design.risks#1");
        assertThat(design().callCount()).as("the call that crossed the budget was sent, and the next was not")
                .isEqualTo(1);
        ValidationResult refused = guard.validate("", FakeOperationContext.create());
        assertThat(refused.isValid()).isFalse();
        assertThat(refused.getErrors()).singleElement().satisfies(error -> {
            assertThat(error.getSeverity()).isEqualTo(ValidationSeverity.CRITICAL);
            assertThat(error.getMessage()).isEqualTo("design-model has used up its token-budget");
        });
        assertThat(guard.getName()).isEqualTo(SpendGuardRail.NAME);
        assertThat(guard.getDescription()).isNotBlank();
        assertThat(this.registry.find(AppMeters.GUARDRAIL_VIOLATION).tag("rule", ReasonCode.BUDGET.code()).counters())
                .isNotEmpty();
    }

    private ScriptedChatModel decision() {
        return this.scripts.of(ModelProvider.OLLAMA);
    }

    private ScriptedChatModel design() {
        return this.scripts.of(ModelProvider.ANTHROPIC);
    }
}
