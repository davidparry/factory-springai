package com.davidparry.factory.domain.run;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;

class PublicationPolicyTest {

    private static final ContextId FACTORY = new ContextId("factory");

    private static final ContextId LEDGER = new ContextId("project:ledger");

    @Test
    void byDefaultARunWritesToEveryContextItReadsWhateverItAsked() {
        PublicationPolicy policy = PublicationPolicy.everyContext();

        assertThat(policy.targets(List.of(FACTORY, LEDGER), List.of(LEDGER))).containsExactly(FACTORY, LEDGER);
        assertThat(policy.targets(List.of(FACTORY), List.of())).containsExactly(FACTORY);
    }

    @Test
    void whenAskedARunWritesOnlyWhereItAskedReadOrNotAndNowhereWhenItAskedNothing() {
        PublicationPolicy policy = PublicationPolicy.requested();

        assertThat(policy.targets(List.of(FACTORY, LEDGER), List.of(LEDGER))).containsExactly(LEDGER);
        assertThat(policy.targets(List.of(FACTORY), List.of(LEDGER))).containsExactly(LEDGER);
        assertThat(policy.targets(List.of(FACTORY, LEDGER), List.of())).isEmpty();
    }
}
