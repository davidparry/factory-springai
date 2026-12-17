package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class MemoryScopeTest {

    private static final MemoryScope BILLING = new MemoryScope(" acme ", "factory", "Billing", null);

    @Test
    void aScopeNamesItsTenantFactoryAndProjectAndARepositoryOnlyWhenOneWasRead() {
        assertThat(BILLING).isEqualTo(new MemoryScope("acme", "factory", "Billing", "  "));
        assertThat(BILLING.repository()).isNull();
        assertThat(BILLING.withRepository(" https://git.example.com/acme/billing.git ").repository())
                .isEqualTo("https://git.example.com/acme/billing.git");
        assertThat(BILLING.withRepository("/srv/billing").withRepository(null)).isEqualTo(BILLING);
    }

    @Test
    void aScopeNeedsATenantAFactoryAndAProject() {
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryScope(null, "factory", "Billing", null))
                .withMessage("A memory scope needs a tenant");
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryScope("acme", " ", "Billing", null))
                .withMessage("A memory scope needs a factory");
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryScope("acme", "factory", "", null))
                .withMessage("A memory scope needs a project");
    }

    /** The repository a run read keeps no memory apart; a tenant, a factory or a project does. */
    @Test
    void twoScopesShareAProjectWhenTheirTenantFactoryAndProjectMatch() {
        assertThat(BILLING.sharesProject(BILLING.withRepository("/srv/billing"))).isTrue();
        assertThat(BILLING.sharesProject(new MemoryScope("globex", "factory", "Billing", null))).isFalse();
        assertThat(BILLING.sharesProject(new MemoryScope("acme", "second", "Billing", null))).isFalse();
        assertThat(BILLING.sharesProject(new MemoryScope("acme", "factory", "Search", null))).isFalse();
        assertThatNullPointerException().isThrownBy(() -> BILLING.sharesProject(null)).withMessage("other");
    }
}
