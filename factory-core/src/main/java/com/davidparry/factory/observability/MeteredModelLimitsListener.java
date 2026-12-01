package com.davidparry.factory.observability;

import java.util.Objects;

import io.micrometer.core.instrument.MeterRegistry;

import com.davidparry.factory.adapter.llm.ModelLimitsListener;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;

/**
 * Counts profile mismatches as guardrail violations with rule {@code model-limits}. The model id
 * is a tag because the allow-list keeps it bounded; the check runs outside any step.
 */
public class MeteredModelLimitsListener implements ModelLimitsListener {

    private final MeterRegistry registry;

    public MeteredModelLimitsListener(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public void mismatch(ModelRole role, String model, boolean disabled) {
        this.registry.counter(AppMeters.GUARDRAIL_VIOLATION, AppMeters.guardrailTags(
                ReasonCode.MODEL_LIMITS.code(), null, model, disabled ? "disabled" : "mismatch")).increment();
    }
}
