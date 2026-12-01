package com.davidparry.factory.domain.improvement;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TurnDraftTest {

    @Test
    void attemptsAreNumberedFromOneAndAScreenTurnHasNone() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TurnDraft("readiness", 0, null, "qwen3:8b", TurnKind.MODEL, "reply"))
                .withMessageContaining("numbered from 1");
        assertThat(new TurnDraft(null, null, null, null, TurnKind.SCREEN, "outcome: allowed").attempt()).isNull();
    }
}
