package com.davidparry.factory.adapter.llm;

import java.util.List;
import java.util.Objects;

import com.embabel.agent.api.validation.guardrails.UserInputGuardRail;
import com.embabel.agent.core.Blackboard;
import com.embabel.common.core.validation.ValidationError;
import com.embabel.common.core.validation.ValidationResult;
import com.embabel.common.core.validation.ValidationSeverity;

/**
 * Embabel's budget guardrail on one role's calls: it refuses a call, before it is sent, when the
 * model the role would get has used up a spend budget. The role gets such a model only once every
 * one of its models has used one up. Spend is counted after each call returns, so the call that
 * crosses a limit is paid for and the one after it is refused.
 */
public final class SpendGuardRail implements UserInputGuardRail {

    /** The name Embabel reports a refusal under. */
    public static final String NAME = "SpendGuardRail";

    private final FactoryRoleResolver resolver;

    private final String role;

    public SpendGuardRail(FactoryRoleResolver resolver, String role) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.role = Objects.requireNonNull(role, "role");
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "Refuses a call to a model that has used up a spend budget";
    }

    @Override
    public ValidationResult validate(String input, Blackboard blackboard) {
        return this.resolver.overBudget(this.role)
                .map(spent -> new ValidationResult(false, List.of(new ValidationError("SPEND_BUDGET_USED",
                        "%s has used up its %s".formatted(spent.model(), spent.budget()), ValidationSeverity.CRITICAL))))
                .orElseGet(() -> new ValidationResult(true, List.of()));
    }
}
