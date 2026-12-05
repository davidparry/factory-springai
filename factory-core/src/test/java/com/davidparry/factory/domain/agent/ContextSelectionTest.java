package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ContextSelectionTest {

    @Test
    void aSelectionWithoutIdsOrAReasonHasNone() {
        ContextSelection selection = new ContextSelection(null, 0.9, null);

        assertThat(selection.ids()).isEmpty();
        assertThat(selection.reason()).isEmpty();
    }
}
