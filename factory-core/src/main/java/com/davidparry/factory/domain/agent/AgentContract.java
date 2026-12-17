package com.davidparry.factory.domain.agent;

import java.util.HashSet;
import java.util.List;

/**
 * What an agent's step promises, from its pack's front matter: the version of its contract, which
 * memory recorded under another version is not reused across, and the checks that must be bound to
 * it before the factory starts.
 *
 * @param version the {@code contract-version}, 1 unless the pack says otherwise
 * @param requiredChecks the {@code required-checks}, in the order the pack lists them
 */
public record AgentContract(int version, List<CheckId> requiredChecks) {

    public AgentContract {
        if (version < 1) {
            throw new IllegalArgumentException("A contract version starts at 1, not " + version);
        }
        requiredChecks = requiredChecks == null ? List.of() : List.copyOf(requiredChecks);
        if (new HashSet<>(requiredChecks).size() != requiredChecks.size()) {
            throw new IllegalArgumentException("A contract lists a required check more than once");
        }
    }

    /** Version 1, requiring no check. */
    public static AgentContract defaults() {
        return new AgentContract(1, List.of());
    }
}
