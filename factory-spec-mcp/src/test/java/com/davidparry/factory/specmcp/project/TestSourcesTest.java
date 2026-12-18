package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TestSourcesTest {

    private static final String TEST = "src/test/java/com/shop/cart/CartTest.java";

    @TempDir
    Path dir;

    @Test
    void aTestSourceOrFeatureFileIsWrittenUnderTheUnitsTestRootsAndReplacedOnlyWhenAsked() throws IOException {
        Disk disk = ProjectInspectorTest.bootProject(new Disk(this.dir));
        Unit unit = new ProjectInspector(disk.root, RunSettings.OFF).inspect().unit(".");
        TestSources sources = new TestSources(disk.root);

        assertThat(sources.write(unit, TEST, "class CartTest {}", false)).containsEntry("unit", ".")
            .containsEntry("path", TEST).containsEntry("bytes", 17).containsEntry("replaced", false)
            .containsEntry("nextStep", "Call run_tests when every test is written: each new test must fail until the "
                    + "production code exists.");
        assertThat(sources.write(unit, "src/test/resources/features/./cart.feature", "Feature: Cart\n", false))
            .containsEntry("path", "src/test/resources/features/cart.feature")
            .containsEntry("nextStep", "Call step_definitions_find to see which of its steps lack a definition.");
        assertThatThrownBy(() -> sources.write(unit, TEST, "class CartTest { }", false))
            .hasMessage(TEST + ": already exists. Pass replace=true to write over it.");
        assertThat(sources.write(unit, TEST, "class CartTest { }", true)).containsEntry("replaced", true);
        assertThat(Files.readString(disk.root.resolve(TEST))).isEqualTo("class CartTest { }");
    }

    @Test
    void anythingButATestSourceOrFeatureFileOfTheUnitIsOutOfReach() {
        Disk disk = ProjectInspectorTest.bootProject(new Disk(this.dir));
        Unit unit = new ProjectInspector(disk.root, RunSettings.OFF).inspect().unit(".");
        TestSources sources = new TestSources(disk.root);

        for (String path : new String[] { "src/main/java/com/shop/Evil.java", "pom.xml", "src/test/java/../../../pom.xml",
                "src/test/java/notes.txt", "src/main/resources/cart.feature" }) {
            assertThatThrownBy(() -> sources.write(unit, path, "x", true))
                .hasMessageStartingWith(path + ": unit . takes test sources under [src/test/java] ending in ")
                .hasMessageEndingWith(", and feature files under [src/test/resources, src/test/resources/features]; "
                        + "this path is neither.");
        }
        assertThatThrownBy(() -> sources.write(unit, TEST, "x".repeat(TestSources.LIMIT + 1), false))
            .hasMessage(TEST + ": 131073 bytes is over the 131072-byte limit for one test source.");
        Unit untestable = new Unit(unit.id(), unit.dir(), unit.ecosystem(), unit.build(), unit.code(), unit.frameworks(),
                unit.paths(), unit.gaps(), unit.recipes(), false);
        assertThatThrownBy(() -> sources.write(untestable, TEST, "x", false))
            .hasMessage("Unit . is not one the factory writes tests for.");
    }
}
