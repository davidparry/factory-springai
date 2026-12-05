package com.davidparry.factory.domain.design;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ComponentDraftTest {

    @Test
    void aComponentNeedsAnIdAndAName() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ComponentDraft.Component(" ", "Billing", null, null))
                .withMessageContaining("needs an id");
        assertThatIllegalArgumentException().isThrownBy(() -> new ComponentDraft.Component("billing", null, null, null))
                .withMessageContaining("needs a name");
        assertThatIllegalArgumentException().isThrownBy(() -> new ComponentDraft.Component(null, "Billing", null, null))
                .withMessage("A component needs an id");
        assertThatIllegalArgumentException().isThrownBy(() -> new ComponentDraft.Component("billing", " ", null, null))
                .withMessage("A component needs a name");
    }

    @Test
    void whatADraftLeavesOutIsEmpty() {
        ComponentDraft.Component component = new ComponentDraft.Component("billing", "Billing", null, null);
        ComponentDraft draft = new ComponentDraft(null, null);

        assertThat(component.responsibility()).isEmpty();
        assertThat(component.requirementIds()).isEmpty();
        assertThat(draft.components()).isEmpty();
        assertThat(draft.rationale()).isEmpty();
    }
}
