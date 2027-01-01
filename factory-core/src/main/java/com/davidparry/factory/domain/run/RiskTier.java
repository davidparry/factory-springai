package com.davidparry.factory.domain.run;

import java.util.Locale;
import java.util.Optional;

/**
 * How much care a run's work calls for. Every tier may run, and no tier adds an approval step,
 * though the factory's tools are not read-only: the factory writes the checkout's requirements
 * catalog through the spec server, and a client's build runs in a hardened container unless the
 * sandbox is the host.
 */
public enum RiskTier {

    LOW("low"),

    MEDIUM("medium"),

    HIGH("high");

    private final String code;

    RiskTier(String code) {
        this.code = code;
    }

    /** The tier as an API and a board reader spell it, such as {@code low}. */
    public String code() {
        return this.code;
    }

    /** The tier {@code raw} spells, in any letter case, or empty when it spells none. */
    public static Optional<RiskTier> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String folded = raw.trim().toLowerCase(Locale.ROOT);
        for (RiskTier tier : values()) {
            if (tier.code.equals(folded)) {
                return Optional.of(tier);
            }
        }
        return Optional.empty();
    }

    @Override
    public String toString() {
        return this.code;
    }
}
