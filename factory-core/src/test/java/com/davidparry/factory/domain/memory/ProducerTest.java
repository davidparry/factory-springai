package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ProducerTest {

    @Test
    void aSourceIsNamedAndTrimmed() {
        assertThat(Producer.source(" run-intake ")).hasToString("source:run-intake");
        assertThat(Producer.agent("design.components")).hasToString("agent:design.components");
        assertThat(Producer.human()).hasToString("human:human");
    }

    @Test
    void aProducerNeedsAName() {
        assertThatIllegalArgumentException().isThrownBy(() -> Producer.source(" "))
                .withMessage("A producer needs a name");
        assertThatIllegalArgumentException().isThrownBy(() -> Producer.agent(null))
                .withMessage("A producer needs a name");
    }

    @Test
    void aHumanCarriesNoIdentifier() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Producer(Producer.Kind.HUMAN, "ana@example.com"))
                .withMessage("A human producer carries no identifier; use Producer.human()");
    }
}
