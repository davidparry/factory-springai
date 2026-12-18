package com.davidparry.factory.specmcp.features;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeatureEditTest {

    private static final String CART = "src/test/resources/features/cart.feature";

    private static final String SHOP = """
            Feature: Shop

              @smoke @REQ-001 @wip
              Scenario: Add
                Given an empty cart
                When I add these books:
                  | title |
                  | Dune  |
                Then the cart says:
                  \"""
                  1 item
                  \"""

              @smoke
              Scenario Outline: Many
                Given <n> books
                Examples:
                  | n |
                  | 2 |

              Scenario: Plain
                Given nothing

              Scenario: Empty
            """;

    private static final List<String> STEPS = List.of("Given an empty cart");

    @TempDir
    Path dir;

    Path root;

    FeatureEdit edit;

    @BeforeEach
    void root() throws IOException {
        this.root = this.dir.toRealPath();
        this.edit = new FeatureEdit(this.root);
    }

    @Test
    void aNewFeatureFileHoldsItsFeatureLineAndEachScenarioGoesAfterTheLastTaggedWithItsRequirement() {
        assertThat(this.edit.create(CART, "  Cart  ")).containsEntry("path", CART).containsEntry("name", "Cart")
            .containsEntry("nextStep", "Call scenario_add to add a scenario tagged with the requirement it covers.");
        assertThat(read(CART)).isEqualTo("Feature: Cart\n");

        Map<String, Object> added = this.edit.addScenario(CART, "REQ-001", "Add an item",
                List.of("Given an empty cart", "  When I add a book  ", "Then the cart holds 1 item"));
        this.edit.addScenario(CART, "@REQ-002", "Remove an item", List.of("Given a cart with a book", "* I remove it"));

        assertThat(added).containsEntry("feature", CART).containsEntry("scenario", "Add an item")
            .containsEntry("tag", "@REQ-001")
            .containsEntry("steps", List.of("Given an empty cart", "When I add a book", "Then the cart holds 1 item"))
            .containsEntry("nextStep", "Call step_definitions_find to see which steps lack a definition.");
        assertThat(read(CART)).isEqualTo("""
                Feature: Cart

                  @REQ-001
                  Scenario: Add an item
                    Given an empty cart
                    When I add a book
                    Then the cart holds 1 item

                  @REQ-002
                  Scenario: Remove an item
                    Given a cart with a book
                    * I remove it
                """);
    }

    @Test
    void aFeatureFileIsCreatedOnlyWithANameOnOneLineAtAFreePathOutsideHiddenDirectoriesAndBuildOutput() {
        file(CART, "Feature: Cart\n");
        assertThatThrownBy(() -> this.edit.create("a.feature", " ")).hasMessage("name: give a name on one line.");
        assertThatThrownBy(() -> this.edit.create("a.feature", "Cart\nPay")).hasMessage("name: give a name on one line.");
        assertThatThrownBy(() -> this.edit.create("a.feature", "Cart\rPay")).hasMessage("name: give a name on one line.");
        assertThatThrownBy(() -> this.edit.create("cart.txt", "Cart"))
            .hasMessage("cart.txt: a feature file's name ends in .feature.");
        assertThatThrownBy(() -> this.edit.create("../cart.feature", "Cart"))
            .hasMessage("../cart.feature: resolves outside the project root.");
        assertThatThrownBy(() -> this.edit.create(".spec/cart.feature", "Cart")).hasMessage(".spec/cart.feature: "
                + "feature files are read only outside hidden directories and build output; choose another path.");
        assertThatThrownBy(() -> this.edit.create("target/cart.feature", "Cart")).hasMessage("target/cart.feature: "
                + "feature files are read only outside hidden directories and build output; choose another path.");
        assertThatThrownBy(() -> this.edit.create(CART, "Cart"))
            .hasMessage(CART + ": already exists. Call feature_read to see it.");
    }

    @Test
    void aHandWrittenFileKeepsItsIndentationLineEndingsHeaderAndClosingComments() {
        file(CART, "# owned by the shop team\r\n@cart\r\nFeature: Cart\r\n\r\n    Scenario: Old\r\n        Given a\r\n"
                + "\r\n# closing\r\n");
        this.edit.addScenario(CART, "REQ-003", "New", List.of("Given b"));

        assertThat(read(CART)).isEqualTo("# owned by the shop team\r\n@cart\r\nFeature: Cart\r\n\r\n    Scenario: Old\r\n"
                + "        Given a\r\n\r\n    @REQ-003\r\n    Scenario: New\r\n        Given b\r\n\r\n# closing\r\n");
    }

    @Test
    void aScenarioWithoutStepsIndentsNewStepsBelowItsKeyword() {
        file(CART, "Feature: Cart\n\n   Scenario: Bare\n");
        this.edit.addScenario(CART, "REQ-001", "Pay", List.of("Given a cart"));

        assertThat(read(CART))
            .isEqualTo("Feature: Cart\n\n   Scenario: Bare\n\n   @REQ-001\n   Scenario: Pay\n     Given a cart\n");
    }

    @Test
    void anUpdateRetagsOrReplacesTheStepsOfOneScenarioAndKeepsItsOtherTagsTablesAndExamples() {
        file(CART, SHOP);

        Map<String, Object> retagged = this.edit.updateScenario(CART, "Add", "REQ-009", null);
        assertThat(retagged).containsEntry("tag", "@REQ-009")
            .containsEntry("steps", List.of("Given an empty cart", "When I add these books:", "Then the cart says:"));
        this.edit.updateScenario(CART, "Add", null, List.of("Given a full cart", "Then it is full"));
        assertThat(this.edit.updateScenario(CART, "Many", "REQ-004", List.of("Given <n> magazines")))
            .containsEntry("tag", "@REQ-004").containsEntry("steps", List.of("Given <n> magazines"));
        this.edit.updateScenario(CART, "Empty", "REQ-005", List.of("Given nothing at all"));
        assertThat(this.edit.updateScenario(CART, "Plain", null, List.of("Given something"))).containsEntry("tag", null);

        assertThat(read(CART)).isEqualTo("""
                Feature: Shop

                  @smoke @REQ-009 @wip
                  Scenario: Add
                    Given a full cart
                    Then it is full

                  @smoke
                  @REQ-004
                  Scenario Outline: Many
                    Given <n> magazines
                    Examples:
                      | n |
                      | 2 |

                  Scenario: Plain
                    Given something

                  @REQ-005
                  Scenario: Empty
                    Given nothing at all
                """);
        assertThatThrownBy(() -> this.edit.updateScenario(CART, "Empty", null, null))
            .hasMessage("Give req, steps or both: nothing would change.");
        assertThatThrownBy(() -> this.edit.updateScenario(CART, "Gone", "REQ-001", null))
            .hasMessage(CART + ": no scenario named \"Gone\". Call feature_read to see its scenarios.");
    }

    @Test
    void aDeletedScenarioTakesItsTagsAndTheBlankLinesBeforeItWithIt() {
        file(CART, "Feature: Cart\n  @REQ-001\n  Scenario: First\n    Given a\n\n  @REQ-002\n  Scenario: Second\n"
                + "    Given b\n\n  Scenario: Third\n    Given c\n");

        assertThat(this.edit.deleteScenario(CART, "Second")).containsEntry("feature", CART)
            .containsEntry("deleted", "Second").containsEntry("scenarios", 2)
            .containsEntry("nextStep", "Call validate_spec: a requirement whose only scenario this was has none now.");
        assertThat(read(CART))
            .isEqualTo("Feature: Cart\n  @REQ-001\n  Scenario: First\n    Given a\n\n  Scenario: Third\n    Given c\n");
        this.edit.deleteScenario(CART, "First");
        assertThat(read(CART)).isEqualTo("Feature: Cart\n\n  Scenario: Third\n    Given c\n");
        assertThatThrownBy(() -> this.edit.deleteScenario(CART, "First"))
            .hasMessage(CART + ": no scenario named \"First\". Call feature_read to see its scenarios.");
    }

    @Test
    void anEditIsRefusedWhenTheFileOrItsArgumentsAreNotWhatItNeedsAndNothingIsWritten() {
        file(CART, "Feature: Cart\n\n  Scenario: Add\n    Given a\n");
        file("broken.feature", "Scenario: no feature\n");
        file("de.feature", "# language: de\nFunktionalität: Warenkorb\n");

        assertThatThrownBy(() -> this.edit.addScenario("cart.txt", "REQ-001", "Pay", STEPS))
            .hasMessage("cart.txt: not a feature file; its name ends in .feature.");
        assertThatThrownBy(() -> this.edit.addScenario("gone.feature", "REQ-001", "Pay", STEPS))
            .hasMessage("gone.feature: no such feature file. Call feature_create first.");
        assertThatThrownBy(() -> this.edit.addScenario("broken.feature", "REQ-001", "Pay", STEPS))
            .hasMessageStartingWith("broken.feature: not valid Gherkin - ");
        assertThatThrownBy(() -> this.edit.addScenario(CART, "bogus", "Pay", STEPS))
            .hasMessage("req \"bogus\" is not a requirement id such as REQ-001.");
        assertThatThrownBy(() -> this.edit.addScenario(CART, "REQ-001", "Pay", List.of()))
            .hasMessage("steps: give at least one Gherkin step, such as \"Given an empty cart\".");
        assertThatThrownBy(() -> this.edit.addScenario(CART, "REQ-001", "Pay", List.of("Givn a cart")))
            .hasMessage("steps: \"Givn a cart\" is not one Gherkin step; start it with Given, When, Then, And or But "
                    + "and keep it on one line.");
        assertThatThrownBy(() -> this.edit.addScenario(CART, "REQ-001", "Add", STEPS))
            .hasMessage(CART + ": a scenario named \"Add\" already exists. Call scenario_update to change it.");
        assertThatThrownBy(() -> this.edit.addScenario("de.feature", "REQ-001", "Bezahlen", STEPS))
            .hasMessageStartingWith("The edit was not written: it would leave de.feature: not valid Gherkin - ");
        assertThat(read("de.feature")).isEqualTo("# language: de\nFunktionalität: Warenkorb\n");
        assertThat(read(CART)).isEqualTo("Feature: Cart\n\n  Scenario: Add\n    Given a\n");
    }

    private void file(String path, String content) {
        try {
            Path file = this.root.resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private String read(String path) {
        try {
            return Files.readString(this.root.resolve(path));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
