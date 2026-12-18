package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectFilesTest {

    @TempDir
    Path dir;

    ProjectFiles files;

    @BeforeEach
    void project() throws IOException {
        Path root = Files.createDirectories(this.dir.resolve("project")).toRealPath();
        Files.writeString(root.resolve("pom.xml"), "<project/>");
        Files.createDirectories(root.resolve("src"));
        Files.writeString(this.dir.resolve("outside.txt"), "secret");
        this.files = new ProjectFiles(root);
    }

    @Test
    void onlyARegularFileInsideTheRootExists() {
        assertThat(this.files.exists("pom.xml")).isTrue();
        assertThat(this.files.exists("src")).isFalse();
        assertThat(this.files.exists("missing.xml")).isFalse();
        assertThat(this.files.exists("../outside.txt")).isFalse();
    }

    @Test
    void aFileReadsWholeAndAnythingElseReadsAsNothing() throws IOException {
        assertThat(this.files.read("pom.xml")).contains("<project/>");
        assertThat(this.files.read("src")).isEmpty();
        assertThat(this.files.read("../outside.txt")).isEmpty();
        this.files.write("src/test/java/A.java", "class A {}");
        assertThat(this.files.read("src/test/java/A.java")).contains("class A {}");
    }

    @Test
    void aFileThatIsNotTextIsRefused() throws IOException {
        this.files.write("broken.txt", "");
        Files.write(this.dir.resolve("project/broken.txt"), new byte[] { (byte) 0xC3, (byte) 0x28 });
        assertThatThrownBy(() -> this.files.read("broken.txt")).isInstanceOf(SpecException.class)
            .hasMessage("broken.txt: not readable - stream did not contain valid UTF-8");
    }
}
