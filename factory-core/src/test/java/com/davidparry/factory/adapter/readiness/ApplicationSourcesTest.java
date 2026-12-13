package com.davidparry.factory.adapter.readiness;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.domain.design.ApplicationRead;
import com.davidparry.factory.domain.design.ApplicationReader;
import com.davidparry.factory.domain.run.ApplicationLocator;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationSourcesTest {

    @TempDir
    Path root;

    @Test
    void aMavenTreeIsReadInPlaceAndNothingIsWrittenThere() throws Exception {
        Path tree = this.root.resolve("ledger-widget");
        Files.createDirectories(tree.resolve("src/main/java/com/acme"));
        Files.writeString(tree.resolve("src/main/java/com/acme/LedgerApplication.java"), "class LedgerApplication {}");
        Files.writeString(tree.resolve("pom.xml"), """
                <project>
                  <artifactId>ledger-widget</artifactId>
                  <properties><java.version>21</java.version></properties>
                  <parent><artifactId>spring-boot-starter-parent</artifactId></parent>
                  <dependencies>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter</artifactId></dependency>
                  </dependencies>
                </project>
                """);
        Files.writeString(tree.resolve("build.gradle"), "plugins { id 'java' }");
        Files.writeString(tree.resolve("package.json"), """
                { "name": "ledger-widget", "dependencies": { "left-pad": "1.0.0" } }
                """);
        Files.writeString(tree.resolve("src/index.js"), "");
        long before = Files.size(tree.resolve("pom.xml"));

        ApplicationRead read = ApplicationSources.read(new ApplicationLocator(tree.toString()), this.root.resolve("cache"));

        assertThat(read.ready()).isTrue();
        assertThat(read.survey().name()).isEqualTo("ledger-widget");
        assertThat(read.survey().language()).contains("java").contains("javascript");
        assertThat(read.survey().build()).contains("maven").contains("gradle").contains("npm");
        assertThat(read.survey().toolchain()).isEqualTo("21");
        assertThat(read.survey().dependencies()).contains("org.springframework.boot:spring-boot-starter", "spring-boot",
                "left-pad");
        assertThat(read.survey().entryPoints()).contains("src/main/java/com/acme/LedgerApplication.java", "src/index.js");
        assertThat(read.survey().text()).contains("ledger-widget");
        assertThat(Files.size(tree.resolve("pom.xml"))).isEqualTo(before);
    }

    @Test
    void otherManifestsAreRecordedWithoutPreferringOne() throws Exception {
        Path go = this.root.resolve("go-widget");
        Files.createDirectories(go.resolve("cmd"));
        Files.writeString(go.resolve("go.mod"), "module example.com/widget\n\ngo 1.22\n");
        Files.writeString(go.resolve("cmd/main.go"), "package main");
        ApplicationRead goRead = ApplicationSources.read(new ApplicationLocator(go.toString()), this.root);
        assertThat(goRead.survey().language()).isEqualTo("go");
        assertThat(goRead.survey().toolchain()).isEqualTo("1.22");
        assertThat(goRead.survey().name()).isEqualTo("example.com/widget");
        assertThat(goRead.survey().entryPoints()).contains("cmd/main.go");

        Path rust = this.root.resolve("rust-widget");
        Files.createDirectories(rust.resolve("src"));
        Files.writeString(rust.resolve("Cargo.toml"), "name=\"ledger\"\n");
        Files.writeString(rust.resolve("src/main.rs"), "fn main() {}");
        assertThat(ApplicationSources.read(new ApplicationLocator(rust.toString()), this.root).survey().language())
                .isEqualTo("rust");

        Path python = this.root.resolve("py-widget");
        Files.createDirectories(python);
        Files.writeString(python.resolve("pyproject.toml"), "name = \"ledger\"\nrequires-python = \">=3.12\"\n");
        Files.writeString(python.resolve("main.py"), "");
        ApplicationRead pythonRead = ApplicationSources.read(new ApplicationLocator(python.toString()), this.root);
        assertThat(pythonRead.survey().language()).isEqualTo("python");
        assertThat(pythonRead.survey().toolchain()).isEqualTo(">=3.12");

        Path dotnet = this.root.resolve("net-widget");
        Files.createDirectories(dotnet);
        Files.writeString(dotnet.resolve("Ledger.csproj"), "<Project><TargetFramework>net8.0</TargetFramework></Project>");
        Files.writeString(dotnet.resolve("Program.cs"), "");
        ApplicationRead net = ApplicationSources.read(new ApplicationLocator(dotnet.toString()), this.root);
        assertThat(net.survey().language()).isEqualTo("csharp");
        assertThat(net.survey().toolchain()).isEqualTo("net8.0");
        assertThat(net.survey().entryPoints()).contains("Program.cs");
    }

    @Test
    void aSessionDirectoryIsTheCheckoutInsideIt() throws Exception {
        Path session = this.root.resolve("99f1cc55-0544-4534-8415-04b9d655cb2b");
        Path checkout = session.resolve("petstore-factory");
        Files.createDirectories(checkout.resolve("src/main/java"));
        Files.writeString(checkout.resolve("src/main/java/PetstoreApplication.java"), "class PetstoreApplication {}");
        Files.writeString(checkout.resolve("pom.xml"), """
                <project>
                  <artifactId>petstore</artifactId>
                  <properties><java.version>25</java.version></properties>
                  <parent><artifactId>spring-boot-starter-parent</artifactId></parent>
                </project>
                """);
        Files.createDirectories(session.resolve(".hidden"));
        Files.writeString(session.resolve(".hidden/pom.xml"), "<project><artifactId>secret-widget</artifactId></project>");
        Files.createDirectories(session.resolve("empty"));
        Files.writeString(session.resolve("notes.txt"), "not a project");

        ApplicationRead read = ApplicationSources.read(new ApplicationLocator(session.toString()), this.root);

        assertThat(read.ready()).isTrue();
        assertThat(read.survey().name()).isEqualTo("petstore");
        assertThat(read.survey().language()).isEqualTo("java");
        assertThat(read.survey().toolchain()).isEqualTo("25");
        assertThat(read.survey().text()).doesNotContain("secret-widget");
    }

    @Test
    void everyCheckoutInASessionDirectoryIsOneSurvey() throws Exception {
        Path session = this.root.resolve("session-two");
        Path javascript = session.resolve("a-js");
        Files.createDirectories(javascript);
        Files.writeString(javascript.resolve("package.json"), """
                { "name": "ledger-js" }
                """);
        writePom(session.resolve("b-java"), "ledger");
        writePom(session.resolve("c-java"), "ledger");

        ApplicationRead read = ApplicationSources.read(new ApplicationLocator(session.toString()), this.root);

        assertThat(read.ready()).isTrue();
        assertThat(read.survey().name()).isEqualTo("ledger-js, ledger, ledger");
        assertThat(read.survey().language()).contains("javascript").contains("java");
        assertThat(read.survey().toolchain()).isEqualTo("21");
        assertThat(read.survey().dependencies()).contains("org.springframework.boot:spring-boot-starter");
        assertThat(read.survey().entryPoints()).contains("ledger/src/main/java/LedgerApplication.java");
    }

    @Test
    void aDirectoryThatCannotBeListedHasNoCheckout() throws Exception {
        Path locked = this.root.resolve("locked");
        Files.createDirectories(locked);
        java.util.Set<java.nio.file.attribute.PosixFilePermission> saved = java.nio.file.Files.getPosixFilePermissions(locked);
        try {
            java.nio.file.Files.setPosixFilePermissions(locked, java.util.Set.of());
            assertThat(ApplicationSources.read(new ApplicationLocator(locked.toString()), this.root).waiting())
                    .isEqualTo("The tree has no recognized build file");
        }
        finally {
            java.nio.file.Files.setPosixFilePermissions(locked, saved);
        }
    }

    private static void writePom(Path tree, String artifact) throws Exception {
        Files.createDirectories(tree.resolve("src/main/java"));
        Files.writeString(tree.resolve("src/main/java/LedgerApplication.java"), "class LedgerApplication {}");
        Files.writeString(tree.resolve("pom.xml"), """
                <project>
                  <artifactId>%s</artifactId>
                  <properties><java.version>21</java.version></properties>
                  <parent><artifactId>spring-boot-starter-parent</artifactId></parent>
                  <dependencies>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter</artifactId></dependency>
                  </dependencies>
                </project>
                """.formatted(artifact));
    }

    @Test
    void aMissingLocatorAnUnrecognizedTreeAndAPrivateUrlDoNotOpenAnything() throws Exception {
        assertThat(ApplicationSources.read(null, this.root).waiting()).isEqualTo("No application was named");
        assertThat(ApplicationSources.read(ApplicationLocator.none(), this.root).ready()).isFalse();
        Path notes = this.root.resolve("notes");
        Files.createDirectories(notes);
        Files.writeString(notes.resolve("README"), "notes");
        assertThat(ApplicationSources.read(new ApplicationLocator(notes.toString()), this.root).waiting())
                .isEqualTo("The tree has no recognized build file");
        assertThat(ApplicationSources.read(new ApplicationLocator(this.root.resolve("missing").toString()), this.root)
                .waiting()).isEqualTo("The application directory is not there");
        assertThat(ApplicationSources.read(ApplicationLocator.parse("ssh://git@github.com/acme/widget.git"), this.root)
                .waiting()).isEqualTo("A private repository is not cloned");
        assertThat(ApplicationLocator.parse(null).missing()).isTrue();
        assertThat(ApplicationLocator.parse("  ").missing()).isTrue();
        assertThat(ApplicationLocator.parse("see https://github.com/acme/widget.git please").publicRemote()).isTrue();
        assertThat(new ApplicationLocator("https://").restricted()).isFalse();
        assertThat(new ApplicationLocator("https://").publicRemote()).isFalse();
        assertThat(new ApplicationLocator("http://github.com/acme/widget.git").restricted()).isTrue();
        assertThat(new ApplicationLocator("git@github.com:acme/widget.git").restricted()).isTrue();
        assertThat(new ApplicationLocator("file:/tmp/widget").restricted()).isTrue();
        assertThat(new ApplicationLocator("https://user:secret@github.com/acme/widget.git").restricted()).isTrue();
        assertThat(ApplicationRead.waiting("closed").ready()).isFalse();
        assertThat(ApplicationReader.NONE.read("anything").waiting()).contains("not read");
    }

    @Test
    void aPublicCloneUsesNoTokenAndAFailedCloneDoesNotCallFurther() throws Exception {
        Path origin = this.root.resolve("origin");
        Files.createDirectories(origin);
        Files.writeString(origin.resolve("pom.xml"), "<project><artifactId>ledger-widget</artifactId></project>");
        assertThat(command(origin, "git", "init")).isZero();
        assertThat(command(origin, "git", "add", "pom.xml")).isZero();
        assertThat(command(origin, "git", "-c", "user.email=test@example.com", "-c", "user.name=test", "commit", "-m",
                "init")).isZero();
        Path dest = this.root.resolve("cache").resolve("copy");
        assertThat(ApplicationSources.shallowClone(origin.toString(), dest)).isNull();
        assertThat(Files.isRegularFile(dest.resolve("pom.xml"))).isTrue();

        Path blocked = Files.createTempFile(this.root, "not-a-dir", ".txt");
        assertThat(ApplicationSources.shallowClone("https://127.0.0.1:1/widget.git", blocked.resolve("child")))
                .contains("cache");
        assertThat(ApplicationSources.read(ApplicationLocator.parse("https://127.0.0.1:1/"), this.root.resolve("clones"))
                .waiting()).contains("could not be cloned");
    }

    @Test
    void anInterruptedCloneStops() throws Exception {
        Path dest = this.root.resolve("hung");
        Thread.currentThread().interrupt();
        try {
            assertThat(ApplicationSources.shallowClone("https://127.0.0.1:1/widget.git", dest))
                    .contains("could not be cloned");
        }
        finally {
            Thread.interrupted();
        }
        assertThat(ApplicationSources.launch(new ProcessBuilder("no-such-factory-git"), dest))
                .contains("could not be cloned");
        assertThat(ApplicationSources.launch(new ProcessBuilder("true"), this.root.resolve("missing-dest")))
                .contains("could not be cloned");
    }

    @Test
    void anUnreadableFileIsRecordedAsEmpty() throws Exception {
        Path tree = this.root.resolve("sealed");
        Files.createDirectories(tree);
        Path pom = tree.resolve("pom.xml");
        Files.writeString(pom, "<project><artifactId>sealed</artifactId><maven.compiler.release>17</maven.compiler.release></project>");
        assertThat(pom.toFile().setReadable(false)).isTrue();
        try {
            ApplicationRead read = ApplicationSources.read(new ApplicationLocator(tree.toString()), this.root);
            assertThat(read.ready()).isTrue();
            assertThat(read.survey().name()).isEqualTo("sealed");
        }
        finally {
            assertThat(pom.toFile().setReadable(true)).isTrue();
        }
    }

    @Test
    void aCachedCloneIsReadAgainAndOddManifestsAreStillNamed() throws Exception {
        Path cache = this.root.resolve("cache");
        Path dest = cache.resolve("widget.git");
        Files.createDirectories(dest);
        Files.writeString(dest.resolve("pom.xml"), """
                <project>
                  <artifactId>ledger-widget</artifactId>
                  <properties><java.version>21</properties>
                  <properties><maven.compiler.release>17</maven.compiler.release></properties>
                  <dependencies>
                    <dependency><artifactId>only-artifact</artifactId></dependency>
                    <dependency><groupId>org.example</groupId></dependency>
                    <dependency><artifactId>open
                  </dependencies>
                </project>
                """);
        ApplicationRead again = ApplicationSources.read(ApplicationLocator.parse("https://example.com/widget.git"), cache);
        assertThat(again.ready()).isTrue();
        assertThat(again.survey().dependencies()).contains("only-artifact");
        assertThat(again.survey().toolchain()).isEqualTo("17");
        assertThat(ApplicationSources.tag("<java.version>21", "java.version")).isEmpty();
        assertThat(ApplicationSources.tag("<project></project>", "artifactId")).isEmpty();
        assertThat(ApplicationSources.reader().read(dest.toString()).ready()).isTrue();

        Path script = this.root.resolve("script-widget");
        Files.createDirectories(script);
        Files.writeString(script.resolve("build.gradle.kts"), "plugins { java }");
        Files.writeString(script.resolve("package.json"), "{ \"name\" }");
        assertThat(ApplicationSources.read(new ApplicationLocator(script.toString()), cache).survey().build())
                .contains("gradle").contains("npm");
        Path loose = this.root.resolve("loose-widget");
        Files.createDirectories(loose);
        Files.writeString(loose.resolve("package.json"), "{ \"version\": \"1\", \"dependencies\": { \"only\"");
        assertThat(ApplicationSources.read(new ApplicationLocator(loose.toString()), cache).survey().build())
                .contains("npm");
        Path odd = this.root.resolve("named-odd");
        Files.createDirectories(odd);
        Files.writeString(odd.resolve("package.json"), "{ \"name\": true }");
        assertThat(ApplicationSources.read(new ApplicationLocator(odd.toString()), cache).survey().name())
                .isEqualTo("named-odd");
        Path open = this.root.resolve("open-name");
        Files.createDirectories(open);
        Files.writeString(open.resolve("package.json"), "{ \"name\": \"noend }");
        assertThat(ApplicationSources.read(new ApplicationLocator(open.toString()), cache).survey().name())
                .isEqualTo("open-name");
        Path array = this.root.resolve("array-widget");
        Files.createDirectories(array);
        Files.writeString(array.resolve("package.json"), "{ \"dependencies\": { left, \"open } }");
        assertThat(ApplicationSources.read(new ApplicationLocator(array.toString()), cache).survey().build())
                .contains("npm");
        Path list = this.root.resolve("list-widget");
        Files.createDirectories(list);
        Files.writeString(list.resolve("package.json"), "{ \"dependencies\": [\"left-pad\"] }");
        assertThat(ApplicationSources.read(new ApplicationLocator(list.toString()), cache).survey().build())
                .contains("npm");

        Path named = this.root.resolve("named-widget");
        Files.createDirectories(named);
        Files.writeString(named.resolve("package.json"), "{ \"name\": true }");
        assertThat(ApplicationSources.read(new ApplicationLocator(named.toString()), cache).survey().name())
                .isEqualTo("named-widget");

        Path cargo = this.root.resolve("cargo-widget");
        Files.createDirectories(cargo.resolve("src"));
        Files.writeString(cargo.resolve("Cargo.toml"), "[package]\nname = \"unterminated\n");
        Files.writeString(cargo.resolve("src/main.rs"), "");
        assertThat(ApplicationSources.read(new ApplicationLocator(cargo.toString()), cache).survey().name())
                .isEqualTo("cargo-widget");
        Path bare = this.root.resolve("bare-widget");
        Files.createDirectories(bare);
        Files.writeString(bare.resolve("Cargo.toml"), "[package]\nversion = \"1\"\n");
        assertThat(ApplicationSources.read(new ApplicationLocator(bare.toString()), cache).survey().name())
                .isEqualTo("bare-widget");
        Path cloned = cache.resolve("cloned.git");
        ApplicationRead copied = ApplicationSources.read(ApplicationLocator.parse("https://example.com/cloned.git"), cache,
                (url, directory) -> {
                    try {
                        Files.createDirectories(directory);
                        Files.writeString(directory.resolve("pom.xml"),
                                "<project><artifactId>cloned</artifactId></project>");
                    }
                    catch (java.io.IOException ex) {
                        return "The public repository could not be cloned";
                    }
                    return null;
                });
        assertThat(copied.survey().name()).isEqualTo("cloned");
        assertThat(cloned).isDirectory();
        Path net = this.root.resolve("two-projects");
        Files.createDirectories(net);
        Files.writeString(net.resolve("B.csproj"), "<Project><TargetFramework>net8.0</TargetFramework></Project>");
        Files.writeString(net.resolve("A.csproj"), "<Project><TargetFramework>net9.0</TargetFramework></Project>");
        assertThat(ApplicationSources.read(new ApplicationLocator(net.toString()), cache).survey().toolchain())
                .isEqualTo("net9.0");

        Path go = this.root.resolve("go-plain");
        Files.createDirectories(go);
        Files.writeString(go.resolve("go.mod"), "module example.com/plain\n");
        assertThat(ApplicationSources.read(new ApplicationLocator(go.toString()), cache).survey().toolchain()).isEmpty();
    }

    @Test
    void anUnreadableDirectoryStillNamesTheBuildFile() throws Exception {
        Path tree = this.root.resolve("hidden");
        Files.createDirectories(tree);
        Files.writeString(tree.resolve("pom.xml"), "<project><artifactId>hidden</artifactId></project>");
        Files.setPosixFilePermissions(tree, java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE,
                java.nio.file.attribute.PosixFilePermission.OWNER_WRITE));
        try {
            ApplicationRead read = ApplicationSources.read(new ApplicationLocator(tree.toString()), this.root);
            assertThat(read.ready()).isTrue();
            assertThat(read.survey().entryPoints()).isEmpty();
        }
        finally {
            Files.setPosixFilePermissions(tree, java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE,
                    java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE));
        }
    }

    private static int command(Path directory, String... command) throws Exception {
        Process process = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true).start();
        process.getInputStream().readAllBytes();
        return process.waitFor();
    }
}
