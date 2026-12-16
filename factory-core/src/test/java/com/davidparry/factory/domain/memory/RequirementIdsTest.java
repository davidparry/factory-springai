package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RequirementIdsTest {

    @Test
    void anIdThatOpensALineIsDefinedInTheOrderItFirstAppears() {
        String requirements = """
                REQ-10: Shoppers store a card for later purchases.
                AC-2. A stored card can be removed.
                  - AC-1) A shopper can pay with a stored card.
                * AC-2: Removing it again does nothing.
                Cards are charged in EUR, as AC-3 says, and UTF-8 names are kept.
                ac-4: lower case is not an id
                """;

        assertThat(RequirementIds.defined(requirements)).containsExactly("REQ-10", "AC-2", "AC-1");
    }

    @Test
    void noTextDefinesNothing() {
        assertThat(RequirementIds.defined(null)).isEmpty();
        assertThat(RequirementIds.defined("Refunds are audited.")).isEmpty();
        assertThat(RequirementIds.covered(null)).isEmpty();
    }

    @Test
    void aRequirementIsCoveredThroughItsCriteria() {
        String requirements = "REQ-1: Shoppers pay by card.\nAC-1: The card is charged.\nAC-2: A receipt is sent.";

        assertThat(RequirementIds.covered(requirements)).containsExactly("AC-1", "AC-2");
    }

    @Test
    void aTextWithNoCriterionHasEveryIdItDefinesCovered() {
        assertThat(RequirementIds.covered("REQ-1: Shoppers pay by card.\nREQ-2: Refunds are audited."))
                .containsExactly("REQ-1", "REQ-2");
    }
}
