package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.CandidateTraits.Effect;
import com.davidparry.factory.domain.agent.CandidateTraits.Lifecycle;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class EligibilityPolicyTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private final EligibilityPolicy policy = new EligibilityPolicy();

    @Test
    void theWorksBoardAndCurrentFactsFromItsContextsAreEligible() {
        MemoryQuery query = query(probe().build(), List.of(BILLING));

        assertThat(this.policy.refusal(query, CandidateTraits.board())).isEmpty();
        assertThat(this.policy.refusal(query, CandidateTraits.fact(BILLING.value(), true))).isEmpty();
    }

    @Test
    void aMemoryFromAContextTheWorkDoesNotRunInIsOutOfScope() {
        CandidateTraits ledger = CandidateTraits.fact("product:ledger", true);

        assertThat(this.policy.refusal(query(probe().build(), List.of(BILLING)), ledger))
                .contains(OmissionReason.OUT_OF_SCOPE);
        assertThat(this.policy.refusal(query(probe().build(), List.of()), CandidateTraits.fact(BILLING.value(), true)))
                .as("a work that runs in no context sees only its own board").contains(OmissionReason.OUT_OF_SCOPE);
    }

    @Test
    void aMemoryThatNoLongerHoldsIsRetired() {
        assertThat(this.policy.refusal(query(probe().build(), List.of(BILLING)),
                CandidateTraits.fact(BILLING.value(), false))).contains(OmissionReason.RETIRED);
    }

    /** Advice reaches only an agent whose pack reads episodes, and no memory may state policy. */
    @Test
    void adviceReachesOnlyAnAgentThatReadsEpisodesAndPolicyReachesNone() {
        CandidateTraits advice = new CandidateTraits(null, Lifecycle.CURRENT, Effect.RECOMMENDATION, null);
        CandidateTraits policy = new CandidateTraits(null, Lifecycle.CURRENT, Effect.APPROVED_POLICY, null);
        MemoryQuery plain = query(probe().build(), List.of());
        MemoryQuery reading = query(probe().episodes(new EpisodesReference(2)).build(), List.of());

        assertThat(this.policy.refusal(plain, advice)).contains(OmissionReason.EFFECT_NOT_PERMITTED);
        assertThat(this.policy.refusal(reading, advice)).isEmpty();
        assertThat(this.policy.refusal(reading, policy)).contains(OmissionReason.EFFECT_NOT_PERMITTED);
    }

    @Test
    void aMemoryWrittenUnderAnotherVersionOfTheAgentsContractIsRefused() {
        MemoryQuery second = query(probe().contract(new AgentContract(2, null)).build(), List.of());

        assertThat(this.policy.refusal(second, new CandidateTraits(null, Lifecycle.CURRENT, Effect.RESPONSE_CONTEXT,
                1))).contains(OmissionReason.OTHER_CONTRACT);
        assertThat(this.policy.refusal(second, new CandidateTraits(null, Lifecycle.CURRENT, Effect.RESPONSE_CONTEXT,
                2))).isEmpty();
    }

    /** A memory that breaks several rules is refused for the first: scope, lifecycle, effect, then contract. */
    @Test
    void theRulesAreAppliedInOrder() {
        MemoryQuery query = query(probe().build(), List.of(BILLING));

        assertThat(this.policy.refusal(query, new CandidateTraits("product:ledger", Lifecycle.RETIRED,
                Effect.APPROVED_POLICY, 9))).contains(OmissionReason.OUT_OF_SCOPE);
        assertThat(this.policy.refusal(query, new CandidateTraits(BILLING.value(), Lifecycle.RETIRED,
                Effect.APPROVED_POLICY, 9))).contains(OmissionReason.RETIRED);
        assertThat(this.policy.refusal(query, new CandidateTraits(BILLING.value(), Lifecycle.CURRENT,
                Effect.APPROVED_POLICY, 9))).contains(OmissionReason.EFFECT_NOT_PERMITTED);
    }

    @Test
    void traitsNeedALifecycleAnEffectAndAFactItsContext() {
        assertThatNullPointerException()
                .isThrownBy(() -> new CandidateTraits(null, null, Effect.RESPONSE_CONTEXT, null))
                .withMessage("lifecycle");
        assertThatNullPointerException().isThrownBy(() -> new CandidateTraits(null, Lifecycle.CURRENT, null, null))
                .withMessage("effect");
        assertThatNullPointerException().isThrownBy(() -> CandidateTraits.fact(null, true)).withMessage("context");
    }

    private static AgentSpec.Builder<String, String> probe() {
        return AgentSpec.of(new AgentId("probe"), String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You weigh memory.")
                .userMessage(input -> input);
    }

    private static MemoryQuery query(AgentSpec<?, ?> spec, List<ContextId> contexts) {
        return new MemoryQuery(spec, "task", new WorkId("w"), 0, contexts,
                new SessionView(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec()), String::length);
    }
}
