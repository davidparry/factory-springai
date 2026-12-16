package com.davidparry.factory.specmcp.catalog;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SpecCatalogTest {

    @Test
    void aFileBesideTheRootHasNoDirectory() {
        assertThat(SpecCatalog.parentDir("payments.json")).isEmpty();
        assertThat(SpecCatalog.parentDir("teams/payments.json")).isEqualTo("teams");
    }

    @Test
    void anIncludeResolvesAgainstTheDirectoryOfTheFileDeclaringIt() {
        assertThat(SpecCatalog.resolveInclude("", "payments.json")).contains("payments.json");
        assertThat(SpecCatalog.resolveInclude("teams", "../payments.json")).contains("payments.json");
        assertThat(SpecCatalog.resolveInclude("teams", "./cards/../refunds.json")).contains("teams/refunds.json");
        assertThat(SpecCatalog.resolveInclude("", "teams//cards.json")).contains("teams/cards.json");
    }

    @Test
    void anIncludeThatLeavesOrNamesTheSpecDirectoryResolvesToNothing() {
        assertThat(SpecCatalog.resolveInclude("", "../payments.json")).isEmpty();
        assertThat(SpecCatalog.resolveInclude("teams", "..")).isEmpty();
        assertThat(SpecCatalog.resolveInclude("", ".")).isEmpty();
    }
}
