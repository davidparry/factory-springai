package com.davidparry.factory.domain.testing;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.MemoryId;

import static com.davidparry.factory.domain.testing.TestingFixtures.unit;
import static org.assertj.core.api.Assertions.assertThat;

class ProjectFactsTest {

    @Test
    void theNewestFactsOnTheBoardWinAndNoneReadsAsNoCheckout() {
        TestingFixtures fixtures = new TestingFixtures();
        assertThat(ProjectFacts.newest(fixtures.board())).isEqualTo(ProjectFacts.none());

        ProjectFacts first = TestingFixtures.shop();
        ProjectFacts second = TestingFixtures.facts(unit(".", "com.shop", List.of(), List.of(), true));
        fixtures.record(MemoryId.PROJECT, first).record(MemoryId.PROJECT, second);

        assertThat(ProjectFacts.newest(fixtures.board())).isEqualTo(second);
        assertThat(new ProjectFacts(null).checkouts()).isEmpty();
    }

    @Test
    void onlyTestableUnitsAreTargetsAndOnlyThoseWithAGapNeedSetup() {
        ProjectFacts.Unit gap = unit("api", "com.shop", List.of("unit-missing"), List.of("maven-junit-jupiter"), true);
        ProjectFacts.Unit done = unit("core", "com.shop", List.of(), List.of(), true);
        ProjectFacts.Unit web = unit("web", "", List.of("bdd-missing"), List.of(), false);
        ProjectFacts facts = TestingFixtures.facts(gap, done, web);

        assertThat(facts.testable()).extracting(target -> target.unit().id()).containsExactly("api", "core");
        assertThat(facts.gaps()).containsExactly(new ProjectFacts.Target("shop", gap));
    }

    @Test
    void aBlankRepositoryNamesTheOnlyCheckoutAndOtherwiseTheNameMustMatch() {
        ProjectFacts.Unit root = unit(".", "com.shop", List.of(), List.of(), true);
        ProjectFacts one = TestingFixtures.facts(root);

        assertThat(one.target(null, ".")).contains(new ProjectFacts.Target("shop", root));
        assertThat(one.target(" ", " . ")).contains(new ProjectFacts.Target("shop", root));
        assertThat(one.target("shop", ".")).contains(new ProjectFacts.Target("shop", root));
        assertThat(one.target("shop", null)).isEmpty();
        assertThat(one.target("shop", "api")).isEmpty();
        assertThat(one.target("other", ".")).isEmpty();

        ProjectFacts two = new ProjectFacts(List.of(one.checkouts().getFirst(),
                new ProjectFacts.Checkout("billing", "", "f2", List.of(root), "")));
        assertThat(two.target("", ".")).isEmpty();
        assertThat(two.target("billing", ".")).contains(new ProjectFacts.Target("billing", root));
    }

    @Test
    void theTextNamesEachCheckoutUnitBuildFrameworkLayoutGapAndRecipe() {
        ProjectFacts.Unit gap = new ProjectFacts.Unit("api", "maven", List.of("java", "kotlin"),
                new ProjectFacts.Build("api/pom.xml", "mvn", false, List.of("no mvn on PATH", "no JDK")), "",
                IntStream.rangeClosed(1, 21).mapToObj(i -> "com.shop.T" + i).toList(), List.of(),
                List.of(new ProjectFacts.Framework("junit-jupiter", "unit", false, List.of()),
                        new ProjectFacts.Framework("cucumber", "bdd", true, List.of("api/pom.xml: cucumber-java"))),
                new ProjectFacts.Layout(List.of("api/src/main/java"), List.of("api/src/test/java"), List.of(),
                        "api/src/test/resources/features", "com.shop.cucumber"),
                List.of("unit-not-wired"), List.of("maven-junit-jupiter"), true);
        ProjectFacts.Unit other = new ProjectFacts.Unit("site", "npm", List.of(), null, null, null, null, null, null,
                null, null, false);
        ProjectFacts facts = new ProjectFacts(List.of(
                new ProjectFacts.Checkout("shop", "https://github.com/acme/shop.git", "f1", List.of(gap), ""),
                new ProjectFacts.Checkout("site", "", "f2", List.of(other), "Only package.json was found.")));

        assertThat(facts.text()).isEqualTo("""
                Checkout shop (https://github.com/acme/shop.git)
                  Unit api: maven, java, kotlin
                    Build: api/pom.xml, run with mvn; this host cannot run it: no mvn on PATH; no JDK
                    Base package: none yet
                    unit framework junit-jupiter, not wired
                    bdd framework cucumber, wired: api/pom.xml: cucumber-java
                    Production code: api/src/main/java
                    Tests: api/src/test/java
                    Features: api/src/test/resources/features, glue: com.shop.cucumber
                    Production types: %s and more
                    Test types: none
                    Gaps: unit-not-wired; recipes: maven-junit-jupiter
                Checkout site
                  Only package.json was found.
                  Unit site: npm (the factory does not set up tests here)
                    Build: , run with ; this host cannot run it:\s
                    Base package: none yet
                    Production code:\s
                    Tests:\s
                    Features: , glue: none yet
                    Production types: none
                    Test types: none
                    Gaps: none; recipes: none
                """.formatted(String.join(", ", IntStream.rangeClosed(1, 20).mapToObj(i -> "com.shop.T" + i).toList())));
        assertThat(ProjectFacts.none().text()).isEqualTo("Project facts: no checkout was inspected.\n");
        assertThat(TestingFixtures.shop().text()).contains("Base package: com.shop", "Production types: com.shop.Cart\n");
    }

    @Test
    void missingFieldsReadAsEmpty() {
        ProjectFacts.Checkout checkout = new ProjectFacts.Checkout(null, null, null, null, null);
        assertThat(checkout).isEqualTo(new ProjectFacts.Checkout("", "", "", List.of(), ""));
        ProjectFacts.Unit unit = new ProjectFacts.Unit(null, null, null, null, null, null, null, null, null, null, null,
                false);
        assertThat(unit).isEqualTo(new ProjectFacts.Unit("", "", List.of(), new ProjectFacts.Build("", "", false, List.of()),
                "", List.of(), List.of(), List.of(), new ProjectFacts.Layout(List.of(), List.of(), List.of(), "", ""),
                List.of(), List.of(), false));
        assertThat(new ProjectFacts.Build(null, null, true, null)).isEqualTo(new ProjectFacts.Build("", "", true, List.of()));
        assertThat(new ProjectFacts.Framework(null, null, true, null))
            .isEqualTo(new ProjectFacts.Framework("", "", true, List.of()));
        assertThat(new ProjectFacts.Layout(null, null, null, null, null))
            .isEqualTo(new ProjectFacts.Layout(List.of(), List.of(), List.of(), "", ""));
    }
}
