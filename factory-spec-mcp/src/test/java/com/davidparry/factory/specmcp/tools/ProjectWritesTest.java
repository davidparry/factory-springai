package com.davidparry.factory.specmcp.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.project.RunSettings;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectWritesTest {

    private static final String POM = "<project>\n  <groupId>com.shop</groupId>\n</project>\n";

    private static final String CART = "package com.shop;\npublic class Cart {}\n";

    private static final String FEATURE = "src/test/resources/features/cart.feature";

    private static final String TEST = "src/test/java/com/shop/CartTest.java";

    @TempDir
    Path dir;

    @TempDir
    Path host;

    @Test
    void theFactorySetsUpAUnitWritesItsScenariosTestsAndStubsAndAsksForItsTestsToRun() {
        Project project = new Project(this.dir).text("pom.xml", POM).text("src/main/java/com/shop/Cart.java", CART);

        assertThat(project.ok("test_setup_apply", Map.of("unit", ".", "recipe", "maven-cucumber", "options",
                Map.of("glue", "com.shop.steps")))).containsEntry("options", Map.of("spring", false, "glue", "com.shop.steps"));
        assertThat(project.ok("test_setup_apply", Map.of("unit", ".", "recipe", "maven-junit-jupiter")))
            .containsEntry("options", Map.of());

        project.ok("feature_create", Map.of("path", FEATURE, "name", "Cart"));
        project.ok("scenario_add", Map.of("feature", FEATURE, "req", "REQ-001", "name", "Add", "steps",
                List.of("Given an empty cart", "When I add a book", "Then the cart holds 1 item")));
        assertThat(project.ok("scenario_update", Map.of("feature", FEATURE, "name", "Add", "req", "REQ-002")))
            .containsEntry("tag", "@REQ-002");
        assertThat(project.ok("scenario_update", Map.of("feature", FEATURE, "name", "Add", "steps",
                List.of("Given a full cart")))).containsEntry("steps", List.of("Given a full cart"));
        project.ok("scenario_add", Map.of("feature", FEATURE, "req", "REQ-003", "name", "Remove", "steps",
                List.of("Given a cart with a book")));
        assertThat(project.ok("scenario_delete", Map.of("feature", FEATURE, "name", "Remove")))
            .containsEntry("scenarios", 1);
        assertThat(project.read(FEATURE)).isEqualTo("Feature: Cart\n\n  @REQ-002\n  Scenario: Add\n    Given a full cart\n");

        assertThat(project.ok("test_source_write", Map.of("unit", ".", "path", TEST, "content", "class CartTest {}")))
            .containsEntry("replaced", false);
        assertThat(project.refused("test_source_write", Map.of("unit", ".", "path", TEST, "content", "class CartTest {}")))
            .isEqualTo(TEST + ": already exists. Pass replace=true to write over it.");
        assertThat(project.ok("test_source_write", Map.of("unit", ".", "path", TEST, "content", "class CartTest { }",
                "replace", true))).containsEntry("replaced", true);

        assertThat(project.ok("stub_write", Map.of("unit", ".", "type", "com.shop.Checkout", "imports",
                List.of("java.util.List"), "constructors",
                List.of(Map.of("parameters", List.of(Map.of("type", "Cart", "name", "cart")))), "methods",
                List.of(Map.of("name", "pay", "returns", "boolean", "parameters",
                        List.of(Map.of("type", "long", "name", "cents"))), Map.of("name", "reset"),
                        Map.of("name", "open", "returns", "Checkout", "static", true)))))
            .containsEntry("kind", "class").containsEntry("members", 4);
        assertThat(project.read("src/main/java/com/shop/Checkout.java")).contains("public Checkout(Cart cart) {")
            .contains("public boolean pay(long cents) {").contains("public void reset() {")
            .contains("public static Checkout open() {");
        assertThat(project.ok("stub_write", Map.of("unit", ".", "type", "com.shop.Gateway", "kind", "interface",
                "methods", List.of(Map.of("name", "charge"))))).containsEntry("kind", "interface");
        assertThat(project.ok("stub_methods_add", Map.of("unit", ".", "type", "com.shop.Cart", "methods",
                List.of(Map.of("name", "count", "returns", "int"))))).containsEntry("added", List.of("count()"))
            .containsEntry("imports", List.of());
        assertThat(project.read("src/main/java/com/shop/Cart.java")).isEqualTo("package com.shop;\npublic class Cart {\n"
                + "\n    public int count() {\n        throw new UnsupportedOperationException(\"not implemented: "
                + "Cart.count\");\n    }\n}\n");
        assertThat(project.refused("stub_methods_add", Map.of("unit", ".", "type", "com.shop.Cart")))
            .isEqualTo("Name at least one method to add to com.shop.Cart.");

        assertThat(project.ok("run_tests", Map.of())).containsEntry("status", "unavailable");
        assertThat(project.ok("run_tests", Map.of("unit", "."))).containsEntry("status", "unavailable");
    }

    @Test
    void testsRunOneUnitAtATimeAndAnUnknownUnitIsRefusedByName() {
        Project project = new Project(this.dir).text("core/pom.xml", POM).text("web/pom.xml", POM);

        assertThat(project.refused("run_tests", Map.of())).isEqualTo("Name the unit: tests run one unit at a time, and "
                + "the units the factory tests here are [core, web].");
        assertThat(project.refused("test_source_write", Map.of("unit", "api", "path", TEST, "content", "")))
            .isEqualTo("No unit 'api' at this root. The units are [core, web]; call project_inspect to see them.");
    }

    @Test
    void onAHostThatMayRunTestsTheRunStartsTheWrapperAndLogsTheOutcome() throws IOException {
        Path javac = this.host.toRealPath().resolve("jdk/bin/javac");
        executable(javac, "#!/bin/sh\n");
        RunSettings settings = new RunSettings(true, Duration.ofSeconds(30),
                Map.of("JAVA_HOME", javac.getParent().getParent().toString(), "PATH", "/usr/bin:/bin"));
        Project project = new Project(this.dir, settings).text("pom.xml", POM).text("src/main/java/com/shop/Cart.java", CART);
        executable(project.root.resolve("mvnw"), """
                #!/bin/sh
                /bin/mkdir -p target/surefire-reports
                echo '<testsuite><testcase classname="CartTest" name="adds"/></testsuite>' > target/surefire-reports/TEST-CartTest.xml
                """);

        assertThat(project.ok("run_tests", Map.of())).containsEntry("status", "passed").containsEntry("tests", 1)
            .containsEntry("phase", "GREEN");
        assertThat(project.ok("get_tdd_state", Map.of())).containsEntry("phase", "GREEN");

        assertThat(project.ok("run_tests", Map.of("unit", ".", "verify", true)))
            .containsEntry("command", "mvnw -B -fae clean verify").containsEntry("verify", true)
            .containsEntry("status", "passed").containsEntry("tests", 1)
            .containsEntry("passedTests", List.of("CartTest > adds"));
    }

    private static void executable(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rwxr-xr-x"));
    }
}
