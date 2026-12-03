package com.davidparry.factory.adapter.llm;

import java.util.Objects;
import java.util.Optional;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.agent.api.validation.guardrails.support.TokenBudgetGuardRail;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.TokenCountEstimator;
import com.embabel.common.core.validation.ValidationSeverity;

import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.StepModels;

/**
 * Sends each step to its agent's role, which {@link FactoryRoleResolver} answers, under the agent's
 * id so its calls count against the agent's budgets. A call to a model that has used up a spend
 * budget, which the role gets only when all of its models have, fails before it is sent, and so
 * does a prompt larger than the chosen model's {@code max-prompt-tokens} or its Ollama window less
 * its reply. Whether the role has a model left to try is the resolver's answer without its last
 * resort.
 */
public final class RoleStepModels implements StepModels {

    private final FactoryRoleResolver resolver;

    private final TokenCountEstimator<String> estimator;

    public RoleStepModels(FactoryRoleResolver resolver, TokenCountEstimator<String> estimator) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.estimator = Objects.requireNonNull(estimator, "estimator");
    }

    @Override
    public PromptRunner prompt(OperationContext context, AgentPack pack) {
        String role = pack.id().value();
        PromptRunner runner = context.ai().withLlm(LlmOptions.withLlmForRole(role)).withId(role)
                .withGuardRails(new SpendGuardRail(this.resolver, role));
        Integer window = this.resolver.choose(role).map(choice -> promptWindow(choice.settings())).orElse(null);
        return window == null ? runner
                : runner.withGuardRails(new TokenBudgetGuardRail(this.estimator, window, ValidationSeverity.CRITICAL));
    }

    @Override
    public Optional<String> available(AgentPack pack) {
        return this.resolver.available(pack.id().value()).map(choice -> choice.settings().model());
    }

    /** The largest prompt {@code settings}' model takes, when its configuration says. */
    static Integer promptWindow(ModelSettings settings) {
        if (settings.maxPromptTokens() != null) {
            return settings.maxPromptTokens();
        }
        if (settings.numCtx() != null) {
            int reply = settings.maxTokens() == null ? 0 : settings.maxTokens();
            return Math.max(1, settings.numCtx() - reply);
        }
        return null;
    }
}
