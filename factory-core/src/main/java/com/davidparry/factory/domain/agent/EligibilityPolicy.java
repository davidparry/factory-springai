package com.davidparry.factory.domain.agent;

import java.util.Optional;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * The hard rules a memory passes before it competes for room, whatever its rank: it belongs to the
 * work or to a context the work runs in, it still holds, the agent may use it for what it is, and
 * it was written under the agent's contract, or under none. Context for the response reaches every
 * agent; advice reaches only an agent whose pack reads episodes; policy reaches none.
 */
public final class EligibilityPolicy {

    /** Why the memory with {@code traits} may not reach {@code query}'s prompt, or empty when it may. */
    public Optional<OmissionReason> refusal(MemoryQuery query, CandidateTraits traits) {
        if (traits.scope() != null
                && query.contexts().stream().map(ContextId::value).noneMatch(traits.scope()::equals)) {
            return Optional.of(OmissionReason.OUT_OF_SCOPE);
        }
        if (traits.lifecycle() == CandidateTraits.Lifecycle.RETIRED) {
            return Optional.of(OmissionReason.RETIRED);
        }
        if (!permitted(query, traits.effect())) {
            return Optional.of(OmissionReason.EFFECT_NOT_PERMITTED);
        }
        if (traits.contractVersion() != null && traits.contractVersion() != query.spec().contract().version()) {
            return Optional.of(OmissionReason.OTHER_CONTRACT);
        }
        return Optional.empty();
    }

    private static boolean permitted(MemoryQuery query, CandidateTraits.Effect effect) {
        return switch (effect) {
            case RESPONSE_CONTEXT -> true;
            case RECOMMENDATION -> query.spec().episodes() != null;
            case APPROVED_POLICY -> false;
        };
    }
}
