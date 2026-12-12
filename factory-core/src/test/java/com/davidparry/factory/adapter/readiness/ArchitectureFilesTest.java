package com.davidparry.factory.adapter.readiness;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.readiness.SourceFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArchitectureFilesTest {

    @Test
    void aCheckoutBecomesFilesMarkersAndACommitAndBuildOutputIsSkipped() throws Exception {
        Path checkout = Files.createTempDirectory("architecture-files");
        Files.writeString(checkout.resolve("README.md"), "R".repeat(20_001));
        Files.writeString(checkout.resolve("README.rst"), "rst");
        Files.writeString(checkout.resolve("README"), "plain");
        Files.writeString(checkout.resolve("pom.xml"), "<project/>");
        Files.writeString(checkout.resolve("build.gradle"), "gradle");
        Files.writeString(checkout.resolve("build.gradle.kts"), "kts");
        Files.writeString(checkout.resolve("settings.gradle"), "settings");
        Files.writeString(checkout.resolve("settings.gradle.kts"), "settings kts");
        Files.writeString(checkout.resolve("package.json"), "{}");
        Files.writeString(checkout.resolve("go.mod"), "module shop");
        Files.createDirectories(checkout.resolve("src"));
        Files.writeString(checkout.resolve("src/App.kt"), "class App");
        Files.writeString(checkout.resolve("src/Widget.ts"), "export class Widget {}");
        Files.writeString(checkout.resolve("src/View.tsx"), "export function View() {}");
        Files.writeString(checkout.resolve("src/Shop.go"), "type Shop struct {}");
        Files.writeString(checkout.resolve("notes.md"), "not a type");
        Files.createSymbolicLink(checkout.resolve("link.java"), checkout.resolve("src/App.kt"));
        Files.createDirectories(checkout.resolve("src"));
        Files.writeString(checkout.resolve("src/target"), "a file whose path is build output");
        Files.createDirectories(checkout.resolve("target"));
        Files.writeString(checkout.resolve("target/Skip.java"), "class Skip {}");
        Files.createDirectories(checkout.resolve("node_modules"));
        Files.writeString(checkout.resolve("node_modules/Skip.java"), "class Skip {}");

        ArchitectureFiles.Reading reading = ArchitectureFiles.read(checkout);

        assertThat(reading.commit()).isEqualTo("none");
        assertThat(reading.files()).extracting(SourceFile::path).contains("src/App.kt", "src/Widget.ts", "src/View.tsx",
                "src/Shop.go", "pom.xml").doesNotContain("target/Skip.java", "node_modules/Skip.java", "link.java", "src/target");
        assertThat(reading.files()).filteredOn(file -> file.path().equals("src/App.kt")).singleElement()
                .extracting(SourceFile::typeName).isEqualTo("App");
        assertThat(reading.files()).filteredOn(file -> file.path().equals("src/Widget.ts")).singleElement()
                .extracting(SourceFile::typeName).isEqualTo("Widget");
        assertThat(reading.files()).filteredOn(file -> file.path().equals("src/View.tsx")).singleElement()
                .extracting(SourceFile::typeName).isEqualTo("View");
        assertThat(reading.files()).filteredOn(file -> file.path().equals("src/Shop.go")).singleElement()
                .extracting(SourceFile::typeName).isEqualTo("Shop");
        assertThat(reading.files()).filteredOn(file -> file.path().equals("notes.md")).singleElement()
                .extracting(SourceFile::typeName).isEqualTo("");
        assertThat(reading.markers().get("README.md")).hasSize(20_000);
        assertThat(reading.markers()).containsEntry("README.rst", "rst").containsEntry("README", "plain")
                .containsEntry("pom.xml", "<project/>").containsEntry("build.gradle", "gradle")
                .containsEntry("build.gradle.kts", "kts").containsEntry("settings.gradle", "settings")
                .containsEntry("settings.gradle.kts", "settings kts").containsEntry("package.json", "{}")
                .containsEntry("go.mod", "module shop");
        assertThat(reading.files().getFirst().blobHash()).hasSize(64);
    }

    @Test
    void aGitCommitIsReadAndARepositoryWithNoCommitStaysNone() throws Exception {
        Path checkout = Files.createTempDirectory("architecture-git");
        git(checkout, "init");
        Files.writeString(checkout.resolve("Bill.java"), "public class Bill {}");
        assertThat(ArchitectureFiles.read(checkout).commit()).isEqualTo("none");
        git(checkout, "config", "user.email", "arch@example.com");
        git(checkout, "config", "user.name", "arch");
        git(checkout, "add", "Bill.java");
        git(checkout, "commit", "-m", "bill");

        assertThat(ArchitectureFiles.read(checkout).commit()).hasSize(40);
    }

    @Test
    void aMissingDirectoryAFileAndAnInterruptedReadDoNotWalk() throws Exception {
        Path missing = Files.createTempDirectory("architecture-missing").resolve("gone");
        assertThat(ArchitectureFiles.read(missing).commit()).isEqualTo("none");
        assertThat(ArchitectureFiles.read(missing).files()).isEmpty();

        Path file = Files.createTempFile("architecture-file", ".txt");
        ArchitectureFiles.Reading reading = ArchitectureFiles.read(file);
        assertThat(reading.commit()).isEqualTo("none");
        assertThat(reading.files()).isEmpty();

        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> ArchitectureFiles.read(file)).isInstanceOf(IllegalStateException.class)
                    .hasMessage("git was interrupted");
        }
        finally {
            Thread.interrupted();
        }

        var constructor = ArchitectureFiles.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance();

        Path directory = Files.createTempDirectory("architecture-not-a-file");
        var markerText = ArchitectureFiles.class.getDeclaredMethod("markerText", Path.class);
        var typeName = ArchitectureFiles.class.getDeclaredMethod("typeName", Path.class, String.class);
        markerText.setAccessible(true);
        typeName.setAccessible(true);
        assertThat(markerText.invoke(null, directory)).isEqualTo("");
        assertThat(typeName.invoke(null, directory, "App.java")).isEqualTo("");
    }

    @Test
    void anUnreadableFileAndAnUnreadableDirectoryFailTheRead() throws Exception {
        Path checkout = Files.createTempDirectory("architecture-locked");
        Path secret = checkout.resolve("Secret.java");
        Files.writeString(secret, "class Secret {}");
        Files.setPosixFilePermissions(secret, Set.of());
        try {
            assertThatThrownBy(() -> ArchitectureFiles.read(checkout)).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Could not hash");
        }
        finally {
            Files.setPosixFilePermissions(secret, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        }

        Path hidden = checkout.resolve("hidden");
        Files.createDirectories(hidden);
        Files.writeString(hidden.resolve("App.java"), "class App {}");
        Files.setPosixFilePermissions(hidden, Set.of());
        try {
            assertThatThrownBy(() -> ArchitectureFiles.read(checkout)).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Could not read");
        }
        finally {
            Files.setPosixFilePermissions(hidden, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
                    PosixFilePermission.OWNER_EXECUTE));
        }
    }

    private static void git(Path directory, String... args) throws Exception {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);
        Process process = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes());
        assertThat(process.waitFor()).as(output).isZero();
    }
}
