package com.davidparry.factory.domain.longterm;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.Producer;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorityTest {

    @Test
    void authorityRunsFromAnInferenceUpToAnApprovedPolicy() {
        assertThat(Authority.APPROVED_POLICY.atLeast(Authority.ACCEPTED_REQUIREMENT)).isTrue();
        assertThat(Authority.HUMAN_ANSWER.atLeast(Authority.HUMAN_ANSWER)).isTrue();
        assertThat(Authority.AGENT_OBSERVATION.atLeast(Authority.HUMAN_ANSWER)).isFalse();
        assertThat(Authority.INFERENCE.atLeast(Authority.AGENT_OBSERVATION)).isFalse();
    }

    @Test
    void withoutAnAuthorityAPropositionTakesItsProducers() {
        assertThat(Authority.of(Producer.human().toString())).isEqualTo(Authority.HUMAN_ANSWER);
        assertThat(Authority.of(Producer.agent("readiness").toString())).isEqualTo(Authority.AGENT_OBSERVATION);
        assertThat(Authority.of(Producer.source("consolidation").toString())).isEqualTo(Authority.INFERENCE);
        assertThat(Authority.of("factory")).isEqualTo(Authority.INFERENCE);
        assertThat(Proposition.stated(new ContextId("product:billing"), "qa:scope", "Q: scope? A: all",
                KnowledgeType.PROCEDURAL, 1.0, 0.8, 0, true, null, "human:human", Instant.EPOCH).authority())
                .isEqualTo(Authority.HUMAN_ANSWER);
    }
}
