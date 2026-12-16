package com.davidparry.factory.specmcp.rules;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.SpecCatalog;
import com.davidparry.factory.specmcp.catalog.SpecFile;

import static com.davidparry.factory.specmcp.rules.Requirements.actionable;
import static com.davidparry.factory.specmcp.rules.Requirements.ask;
import static com.davidparry.factory.specmcp.rules.Requirements.spec;
import static org.assertj.core.api.Assertions.assertThat;

class IdsTest {

    private static SpecFile file(String path, Spec spec, String... includes) {
        spec.includes = List.of(includes);
        return new SpecFile(path, spec);
    }

    @Test
    void anIdIsAnUppercasePrefixADashAndANumber() {
        assertThat(Ids.isIdShape("CLI-009")).isTrue();
        assertThat(Ids.isIdShape("req-1")).isFalse();
        assertThat(Ids.split("CLI2-007")).hasValueSatisfying(parts -> assertThat(parts).containsExactly("CLI2", "007"));
        assertThat(Ids.split("REQ-X1-007")).isEmpty();
        assertThat(Ids.split("REQ-")).isEmpty();
    }

    @Test
    void theNextIdKeepsThePrefixAndWidthTheCatalogAlreadyUses() {
        SpecCatalog catalog = new SpecCatalog(List.of(file("requirements.json",
                spec(ask("ASK-001", Decomposition.Mode.AUTOMATIC), actionable("bad-1"), actionable("CLI-0009"),
                        actionable("CLI-\u0663")))));
        assertThat(Ids.nextId(catalog, "requirements.json")).isEqualTo("CLI-0010");
    }

    @Test
    void aFileWithNoPrefixOfItsOwnTakesItsAncestorsThenAnyFilesThenTheDefault() {
        SpecCatalog inherited = new SpecCatalog(List.of(file("requirements.json", spec(actionable("PAY-004")), "teams/cards.json"),
                file("teams/cards.json", spec(), "refunds.json"), file("teams/refunds.json", spec())));
        assertThat(Ids.prefixFor(inherited, "teams/refunds.json")).isEqualTo("PAY");
        assertThat(Ids.nextId(inherited, "teams/refunds.json")).isEqualTo("PAY-005");
        SpecCatalog sibling = new SpecCatalog(List.of(file("requirements.json", spec(), "cards.json"),
                file("cards.json", spec()), file("other.json", spec(actionable("OPS-001")))));
        assertThat(Ids.prefixFor(sibling, "cards.json")).isEqualTo("OPS");
        SpecCatalog empty = new SpecCatalog(List.of(file("requirements.json", spec())));
        assertThat(Ids.nextId(empty, "requirements.json")).isEqualTo("REQ-001");
    }

    @Test
    void asksAreNumberedApart() {
        assertThat(Ids.nextAskId(List.of(ask("ASK-002", Decomposition.Mode.AUTOMATIC), actionable("REQ-007"))))
            .isEqualTo("ASK-003");
    }

    @Test
    void onlyAsciiDigitsThatFitThirtyTwoBitsAreANumber() {
        assertThat(Ids.parseU32("0000000000042")).hasValue(42);
        assertThat(Ids.parseU32("4294967295")).hasValue(4294967295L);
        assertThat(Ids.parseU32("4294967296")).isEmpty();
        assertThat(Ids.parseU32("12345678901")).isEmpty();
        assertThat(Ids.parseU32("\u0663")).isEmpty();
        assertThat(Ids.parseU32("+1")).isEmpty();
    }
}
