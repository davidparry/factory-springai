package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.SpecException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SourceReaderTest {

    private static final String APPLICATION = "src/main/java/com/shop/ShopApplication.java";

    @TempDir
    Path dir;

    private Disk disk;

    private Unit unit;

    private SourceReader reader;

    @BeforeEach
    void project() {
        this.disk = ProjectInspectorTest.bootProject(new Disk(this.dir))
            .file("src/test/resources/features/cart.feature", "Feature: Cart\n")
            .file("src/test/resources/.env", "TOKEN=secret\n").file("README.md", "# shop\n")
            .file("src/main/resources/application.yml", "server:\n  port: 8080\n");
        this.unit = new ProjectInspector(this.disk.root, RunSettings.OFF).inspect().unit(".");
        this.reader = new SourceReader(this.disk.root);
    }

    @Test
    void aSourceIsReadWholeWhenNoLinesAreNamed() {
        assertThat(this.reader.read(this.unit, APPLICATION, null, null)).containsExactly(Map.entry("unit", "."),
                Map.entry("path", APPLICATION), Map.entry("from", 1L), Map.entry("to", 7), Map.entry("lines", 7),
                Map.entry("content", ProjectInspectorTest.APPLICATION),
                Map.entry("nextStep", "That is the end of the file."));
    }

    @Test
    void aLineRangeIsReadAndTheReplySaysWhereToReadOn() {
        Map<String, Object> read = this.reader.read(this.unit, "src/main/java/com/shop/./ShopApplication.java", 3L, 4L);

        assertThat(read).containsEntry("path", APPLICATION).containsEntry("from", 3L).containsEntry("to", 4)
            .containsEntry("content", "@SpringBootApplication\npublic class ShopApplication {\n")
            .containsEntry("nextStep", "Call source_read again with from 5 to read on.");
        assertThat(this.reader.read(this.unit, APPLICATION, 6L, 100L)).containsEntry("to", 7)
            .containsEntry("content", "    }\n}\n");
    }

    @Test
    void theBuildFileTestResourcesAndFeaturesAreReadToo() {
        assertThat(this.reader.read(this.unit, "pom.xml", null, 1L)).containsEntry("content", "<project>\n");
        assertThat(this.reader.read(this.unit, "src/test/resources/features/cart.feature", null, null))
            .containsEntry("content", "Feature: Cart\n");
        assertThat(this.reader.read(this.unit, "src/test/java/com/shop/ShopApplicationTests.java", null, null))
            .containsEntry("lines", 2);
    }

    @Test
    void aHiddenPathAndEveryPathOutsideTheRootsAreRefused() {
        List.of(".git/HEAD", "src/test/resources/.env", "README.md", "src/main/resources/application.yml",
                "src/main/java/../resources/application.yml", "../outside.java", "/etc/hosts")
            .forEach(path -> assertThatThrownBy(() -> this.reader.read(this.unit, path, null, null)).as(path)
                .isInstanceOf(SpecException.class)
                .hasMessage(path + " is not a file source_read reads: it reads the production, test and test-resource "
                        + "roots of unit '.', its features directory and its build file, and never a hidden path such "
                        + "as .git or .spec."));
    }

    @Test
    void aMissingOrBinaryFileIsNotRead() throws IOException {
        Files.write(this.disk.root.resolve("src/main/java/com/shop/Blob.java"), new byte[] {(byte) 0xff, (byte) 0xfe});

        List.of("src/main/java/com/shop/Nope.java", "src/main/java/com/shop/Blob.java", "src/main/java/com/shop")
            .forEach(path -> assertThatThrownBy(() -> this.reader.read(this.unit, path, null, null)).as(path)
                .isInstanceOf(SpecException.class)
                .hasMessage(path + " is not a text file of at most 1 MiB in unit '.'."));
    }

    @Test
    void linesOutsideTheFileAreRefused() {
        assertThatThrownBy(() -> this.reader.read(this.unit, APPLICATION, 0L, null)).isInstanceOf(SpecException.class)
            .hasMessage("Lines 0 to 399 are not in " + APPLICATION + ", which has 7 lines.");
        assertThatThrownBy(() -> this.reader.read(this.unit, APPLICATION, 8L, null))
            .hasMessage("Lines 8 to 407 are not in " + APPLICATION + ", which has 7 lines.");
        assertThatThrownBy(() -> this.reader.read(this.unit, APPLICATION, 3L, 2L))
            .hasMessage("Lines 3 to 2 are not in " + APPLICATION + ", which has 7 lines.");
    }

    @Test
    void anEmptyFileReadsAsNoLines() {
        this.disk.file("src/main/java/com/shop/Empty.java", "");

        assertThat(this.reader.read(this.unit, "src/main/java/com/shop/Empty.java", null, null))
            .containsEntry("from", 1L).containsEntry("to", 0).containsEntry("lines", 0).containsEntry("content", "")
            .containsEntry("nextStep", "That is the end of the file.");
    }

    @Test
    void oneReadStopsAtItsLineAndSizeLimitsAndCutsALineLongerThanTheSizeLimit() {
        this.disk.file("src/main/java/com/shop/Long.java", "x\n".repeat(450))
            .file("src/main/java/com/shop/Wide.java", ("y".repeat(400) + "\n").repeat(100))
            .file("src/main/java/com/shop/Huge.java", "z".repeat(40_000) + "\nend\n");

        assertThat(this.reader.read(this.unit, "src/main/java/com/shop/Long.java", null, null))
            .containsEntry("to", 400).containsEntry("nextStep", "Call source_read again with from 401 to read on.");
        assertThat(this.reader.read(this.unit, "src/main/java/com/shop/Long.java", 401L, null))
            .containsEntry("to", 450).containsEntry("nextStep", "That is the end of the file.");
        assertThat(this.reader.read(this.unit, "src/main/java/com/shop/Wide.java", null, null))
            .containsEntry("to", 81).containsEntry("nextStep", "Call source_read again with from 82 to read on.");
        Map<String, Object> huge = this.reader.read(this.unit, "src/main/java/com/shop/Huge.java", null, null);
        assertThat(huge).containsEntry("to", 1).containsEntry("lines", 2)
            .containsEntry("content", "z".repeat(SourceReader.LIMIT) + "\n");
    }
}
