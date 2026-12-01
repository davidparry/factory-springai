package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class HumanPageTest {

    @Test
    void aPageOffersAtLeastOneOutcome() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new HumanPage("page", values -> "<p>page</p>", List.of(), "{}", "{}"))
                .withMessage("A request page offers at least one outcome");
    }
}
