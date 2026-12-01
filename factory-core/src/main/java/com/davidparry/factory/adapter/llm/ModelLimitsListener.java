package com.davidparry.factory.adapter.llm;

import com.davidparry.factory.domain.agent.ModelRole;

/**
 * Hears from {@link ModelLimitsVerifier} about every disagreement between a model profile and what
 * the provider reports.
 */
@FunctionalInterface
public interface ModelLimitsListener {

    /**
     * Hears that the profile of {@code model}, resolved for {@code role}, disagrees with its
     * provider; {@code disabled} is true when the model's calls are refused because of it.
     */
    void mismatch(ModelRole role, String model, boolean disabled);

    /** A listener that does nothing, so a mismatch is only logged. */
    static ModelLimitsListener none() {
        return (role, model, disabled) -> {
        };
    }
}
