package com.davidparry.factory.domain.readiness;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RequirementsDocumentTest {

    @Test
    void refusesBlankText() {
        assertThatIllegalArgumentException().isThrownBy(() -> new RequirementsDocument(" "))
                .withMessageContaining("text");
        assertThatIllegalArgumentException().isThrownBy(() -> new RequirementsDocument(null))
                .withMessage("A requirements document needs text");
    }
}
