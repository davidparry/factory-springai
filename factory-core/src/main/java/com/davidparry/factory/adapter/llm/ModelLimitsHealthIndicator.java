package com.davidparry.factory.adapter.llm;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

import com.davidparry.factory.domain.agent.ModelRole;

/**
 * Reports the limits check as health: each category's default model, then every other model an
 * agent may run on, with the status and detail of its check. It is out of service only when a
 * category's default model is disabled.
 *
 * <p>A disabled fallback or agent override is reported but leaves the application up, because the
 * agents still have a model; an unreachable provider or a missing model leaves it up too, because
 * the next call may still succeed.
 */
public class ModelLimitsHealthIndicator implements HealthIndicator {

    private final ModelLimitsVerifier verifier;

    public ModelLimitsHealthIndicator(ModelLimitsVerifier verifier) {
        this.verifier = verifier;
    }

    @Override
    public Health health() {
        Map<String, Object> details = new LinkedHashMap<>();
        Set<String> reported = new HashSet<>();
        boolean disabled = false;
        for (ModelRole role : ModelRole.values()) {
            ModelLimitsVerifier.RoleLimits limits = this.verifier.check(role);
            details.put(role.name().toLowerCase(Locale.ROOT), detail(limits));
            reported.add(limits.model());
            disabled |= limits.status() == ModelLimitsVerifier.Status.DISABLED;
        }
        for (ModelLimitsVerifier.RoleLimits limits : this.verifier.checkAll()) {
            if (reported.add(limits.model())) {
                details.put(limits.model(), detail(limits));
            }
        }
        return (disabled ? Health.outOfService() : Health.up()).withDetails(details).build();
    }

    private static Map<String, Object> detail(ModelLimitsVerifier.RoleLimits limits) {
        return Map.of("model", limits.model(), "category", limits.role().name().toLowerCase(Locale.ROOT), "status",
                limits.status().name().toLowerCase(Locale.ROOT), "detail", limits.detail());
    }
}
