package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpecJarTest {

    @TempDir
    private Path dir;

    @Test
    void aJarOnTheFileSystemIsStartedWhereItIs() throws IOException {
        Path jar = Files.writeString(this.dir.resolve("server.jar"), "a jar");

        assertThat(new SpecJar(jar.toString()).get()).isEqualTo(jar.toFile().getAbsolutePath());
        assertThat(new SpecJar(jar.toUri().toString()).get()).isEqualTo(jar.toFile().getAbsolutePath());
    }

    @Test
    void aJarThatIsNotThereIsRefusedWithWhereItWasLookedFor() {
        Path missing = this.dir.resolve("none.jar");

        assertThatThrownBy(() -> new SpecJar(missing.toString()).get()).isInstanceOf(IllegalStateException.class)
                .hasMessage("The spec MCP server jar " + missing + " is not there: build factory-app, which bundles"
                        + " factory-spec-mcp, or set factory.spec.jar (SPEC_MCP_JAR) to the jar.");
        assertThatThrownBy(() -> new SpecJar("classpath:spec/none.jar").get())
                .hasMessageStartingWith("The spec MCP server jar classpath:spec/none.jar is not there");
    }

    @Test
    void noLocationIsTheJarTheApplicationBundles() {
        for (String location : new String[] { null, " " }) {
            assertThatThrownBy(() -> new SpecJar(location).get())
                    .hasMessageStartingWith("The spec MCP server jar " + SpecJar.BUNDLED + " is not there");
        }
    }

    @Test
    void aClasspathJarThatIsAFileIsStartedWhereItIs() throws IOException {
        Path jar = Files.writeString(Files.createDirectories(this.dir.resolve("classes/spec")).resolve("server.jar"),
                "a jar");
        try (URLClassLoader loader = loader(this.dir.resolve("classes"))) {
            assertThat(new SpecJar("classpath:spec/server.jar", loader, this.dir).get())
                    .isEqualTo(jar.toFile().getAbsolutePath());
        }
    }

    @Test
    void aJarPackedInTheApplicationIsCopiedOutOnce() throws IOException {
        Path scratch = Files.createDirectories(this.dir.resolve("scratch"));
        try (URLClassLoader loader = loader(application())) {
            SpecJar jar = new SpecJar("classpath:spec/server.jar", loader, scratch);
            String copied = jar.get();

            assertThat(Path.of(copied)).hasParent(scratch).hasContent("the server's bytes");
            assertThat(jar.get()).isEqualTo(copied);
            try (Stream<Path> files = Files.list(scratch)) {
                assertThat(files).hasSize(1);
            }
        }
    }

    @Test
    void aJarThatCannotBeCopiedOutIsRefusedWithWhy() throws IOException {
        Path gone = this.dir.resolve("gone");
        try (URLClassLoader loader = loader(application())) {
            assertThatThrownBy(() -> new SpecJar("classpath:spec/server.jar", loader, gone).get())
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageStartingWith("The spec MCP server jar classpath:spec/server.jar could not be copied out"
                            + " of the application: ")
                    .hasCauseInstanceOf(IOException.class);
        }
    }

    /** An application jar that carries {@code spec/server.jar}. */
    private Path application() throws IOException {
        Path application = this.dir.resolve("application.jar");
        try (OutputStream out = Files.newOutputStream(application); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("spec/server.jar"));
            zip.write("the server's bytes".getBytes());
            zip.closeEntry();
        }
        return application;
    }

    private static URLClassLoader loader(Path path) throws IOException {
        return new URLClassLoader(new URL[] { path.toUri().toURL() }, null);
    }
}
