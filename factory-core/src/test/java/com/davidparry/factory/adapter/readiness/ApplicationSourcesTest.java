package com.davidparry.factory.adapter.readiness;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.domain.design.ApplicationRead;
import com.davidparry.factory.domain.design.ApplicationReader;
import com.davidparry.factory.domain.run.ApplicationLocator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

        ApplicationRead read = sources().read(new ApplicationLocator(tree.toString()));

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
        assertThat(sources().read(tree.toString()).ready()).isTrue();
    }

    @Test
    void otherManifestsAreRecordedWithoutPreferringOne() throws Exception {
        Path go = this.root.resolve("go-widget");
        Files.createDirectories(go.resolve("cmd"));
        Files.writeString(go.resolve("go.mod"), "module example.com/widget\n\ngo 1.22\n");
        Files.writeString(go.resolve("cmd/main.go"), "package main");
        ApplicationRead goRead = sources().read(new ApplicationLocator(go.toString()));
        assertThat(goRead.survey().language()).isEqualTo("go");
        assertThat(goRead.survey().toolchain()).isEqualTo("1.22");
        assertThat(goRead.survey().name()).isEqualTo("example.com/widget");
        assertThat(goRead.survey().entryPoints()).contains("cmd/main.go");

        Path rust = this.root.resolve("rust-widget");
        Files.createDirectories(rust.resolve("src"));
        Files.writeString(rust.resolve("Cargo.toml"), "name=\"ledger\"\n");
        Files.writeString(rust.resolve("src/main.rs"), "fn main() {}");
        assertThat(sources().read(new ApplicationLocator(rust.toString())).survey().language()).isEqualTo("rust");

        Path python = this.root.resolve("py-widget");
        Files.createDirectories(python);
        Files.writeString(python.resolve("pyproject.toml"), "name = \"ledger\"\nrequires-python = \">=3.12\"\n");
        Files.writeString(python.resolve("main.py"), "");
        ApplicationRead pythonRead = sources().read(new ApplicationLocator(python.toString()));
        assertThat(pythonRead.survey().language()).isEqualTo("python");
        assertThat(pythonRead.survey().toolchain()).isEqualTo(">=3.12");

        Path dotnet = this.root.resolve("net-widget");
        Files.createDirectories(dotnet);
        Files.writeString(dotnet.resolve("Ledger.csproj"), "<Project><TargetFramework>net8.0</TargetFramework></Project>");
        Files.writeString(dotnet.resolve("Program.cs"), "");
        ApplicationRead net = sources().read(new ApplicationLocator(dotnet.toString()));
        assertThat(net.survey().language()).isEqualTo("csharp");
        assertThat(net.survey().toolchain()).isEqualTo("net8.0");
        assertThat(net.survey().entryPoints()).contains("Program.cs");
    }

    @Test
    void aSessionDirectoryIsTheCheckoutInsideIt() throws Exception {
        Path sandbox = this.root.resolve("sandbox");
        Path session = sandbox.resolve("99f1cc55-0544-4534-8415-04b9d655cb2b");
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

        ApplicationRead read = confined(sandbox, List.of(this.root.resolve("elsewhere")))
                .read(new ApplicationLocator(session.toString()));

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

        ApplicationRead read = sources().read(new ApplicationLocator(session.toString()));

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
            assertThat(sources().read(new ApplicationLocator(locked.toString())).waiting())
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
        assertThat(sources().read((ApplicationLocator) null).waiting()).isEqualTo("No application was named");
        assertThat(sources().read(ApplicationLocator.none()).ready()).isFalse();
        Path notes = this.root.resolve("notes");
        Files.createDirectories(notes);
        Files.writeString(notes.resolve("README"), "notes");
        assertThat(sources().read(new ApplicationLocator(notes.toString())).waiting())
                .isEqualTo("The tree has no recognized build file");
        assertThat(sources().read(new ApplicationLocator(this.root.resolve("missing").toString())).waiting())
                .isEqualTo("The application directory is not there");
        assertThat(sources().read(ApplicationLocator.parse("ssh://git@github.com/acme/widget.git")).waiting())
                .isEqualTo("A private repository is not cloned");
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
        assertThat(sources().shallowClone(origin.toString(), dest)).isNull();
        assertThat(Files.isRegularFile(dest.resolve("pom.xml"))).isTrue();

        Path blocked = Files.createTempFile(this.root, "not-a-dir", ".txt");
        assertThat(sources().shallowClone("https://127.0.0.1:1/widget.git", blocked.resolve("child")))
                .contains("cache");
        assertThat(sources().read(ApplicationLocator.parse("https://127.0.0.1:1/")).waiting())
                .contains("not a public address");
        assertThat(publicSources((url, directory) -> "The public repository could not be cloned")
                .read(ApplicationLocator.parse("https://example.com/widget.git")).waiting())
                .contains("could not be cloned");
    }

    @Test
    void anInterruptedCloneStops() throws Exception {
        Path dest = this.root.resolve("hung");
        Thread.currentThread().interrupt();
        try {
            assertThat(sources().shallowClone("https://127.0.0.1:1/widget.git", dest))
                    .contains("could not be cloned");
        }
        finally {
            Thread.interrupted();
        }
        assertThat(ApplicationSources.launch(new ProcessBuilder("no-such-factory-git"), dest))
                .contains("could not be cloned");
        assertThat(ApplicationSources.launch(new ProcessBuilder("true"), this.root.resolve("missing-dest")))
                .contains("could not be cloned");
        assertThat(ApplicationSources.launch(new ProcessBuilder("false"), dest)).contains("could not be cloned");
        Path slept = this.root.resolve("slept");
        Files.createDirectories(slept);
        assertThat(ApplicationSources.launch(new ProcessBuilder("sleep", "5"), slept, Duration.ofMillis(50)))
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
            ApplicationRead read = sources().read(new ApplicationLocator(tree.toString()));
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
        ApplicationSources reader = publicSources(cache, (url, directory) -> "unused");
        ApplicationRead again = reader.read(ApplicationLocator.parse("https://example.com/widget.git"));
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
        assertThat(sources().read(new ApplicationLocator(script.toString())).survey().build())
                .contains("gradle").contains("npm");
        Path loose = this.root.resolve("loose-widget");
        Files.createDirectories(loose);
        Files.writeString(loose.resolve("package.json"), "{ \"version\": \"1\", \"dependencies\": { \"only\"");
        assertThat(sources().read(new ApplicationLocator(loose.toString())).survey().build()).contains("npm");
        Path odd = this.root.resolve("named-odd");
        Files.createDirectories(odd);
        Files.writeString(odd.resolve("package.json"), "{ \"name\": true }");
        assertThat(sources().read(new ApplicationLocator(odd.toString())).survey().name()).isEqualTo("named-odd");
        Path open = this.root.resolve("open-name");
        Files.createDirectories(open);
        Files.writeString(open.resolve("package.json"), "{ \"name\": \"noend }");
        assertThat(sources().read(new ApplicationLocator(open.toString())).survey().name()).isEqualTo("open-name");
        Path array = this.root.resolve("array-widget");
        Files.createDirectories(array);
        Files.writeString(array.resolve("package.json"), "{ \"dependencies\": { left, \"open } }");
        assertThat(sources().read(new ApplicationLocator(array.toString())).survey().build()).contains("npm");
        Path list = this.root.resolve("list-widget");
        Files.createDirectories(list);
        Files.writeString(list.resolve("package.json"), "{ \"dependencies\": [\"left-pad\"] }");
        assertThat(sources().read(new ApplicationLocator(list.toString())).survey().build()).contains("npm");

        Path named = this.root.resolve("named-widget");
        Files.createDirectories(named);
        Files.writeString(named.resolve("package.json"), "{ \"name\": true }");
        assertThat(sources().read(new ApplicationLocator(named.toString())).survey().name()).isEqualTo("named-widget");

        Path cargo = this.root.resolve("cargo-widget");
        Files.createDirectories(cargo.resolve("src"));
        Files.writeString(cargo.resolve("Cargo.toml"), "[package]\nname = \"unterminated\n");
        Files.writeString(cargo.resolve("src/main.rs"), "");
        assertThat(sources().read(new ApplicationLocator(cargo.toString())).survey().name()).isEqualTo("cargo-widget");
        Path bare = this.root.resolve("bare-widget");
        Files.createDirectories(bare);
        Files.writeString(bare.resolve("Cargo.toml"), "[package]\nversion = \"1\"\n");
        assertThat(sources().read(new ApplicationLocator(bare.toString())).survey().name()).isEqualTo("bare-widget");
        Path stale = cache.resolve("stale.git");
        Files.createDirectories(stale.resolve("src"));
        ApplicationRead replaced = publicSources(cache, (url, directory) -> {
            try {
                Files.createDirectories(directory);
                Files.writeString(directory.resolve("pom.xml"), "<project><artifactId>stale</artifactId></project>");
            }
            catch (java.io.IOException ex) {
                return "The public repository could not be cloned";
            }
            return null;
        }).read(ApplicationLocator.parse("https://example.com/stale.git"));
        assertThat(replaced.ready()).isTrue();
        assertThat(replaced.survey().name()).isEqualTo("stale");
        assertThat(stale.resolve("src")).doesNotExist();
        Path staleDir = publicSources(cache, (url, directory) -> {
            throw new AssertionError("a usable cache is not cloned again");
        }).directory("https://example.com/stale.git");
        assertThat(staleDir).isEqualTo(stale);

        Path cloned = cache.resolve("cloned.git");
        ApplicationRead copied = publicSources(cache, (url, directory) -> {
            try {
                Files.createDirectories(directory);
                Files.writeString(directory.resolve("pom.xml"), "<project><artifactId>cloned</artifactId></project>");
            }
            catch (java.io.IOException ex) {
                return "The public repository could not be cloned";
            }
            return null;
        }).read(ApplicationLocator.parse("https://example.com/cloned.git"));
        assertThat(copied.survey().name()).isEqualTo("cloned");
        assertThat(cloned).isDirectory();
        Path net = this.root.resolve("two-projects");
        Files.createDirectories(net);
        Files.writeString(net.resolve("B.csproj"), "<Project><TargetFramework>net8.0</TargetFramework></Project>");
        Files.writeString(net.resolve("A.csproj"), "<Project><TargetFramework>net9.0</TargetFramework></Project>");
        assertThat(sources().read(new ApplicationLocator(net.toString())).survey().toolchain()).isEqualTo("net9.0");

        Path go = this.root.resolve("go-plain");
        Files.createDirectories(go);
        Files.writeString(go.resolve("go.mod"), "module example.com/plain\n");
        assertThat(sources().read(new ApplicationLocator(go.toString())).survey().toolchain()).isEmpty();
    }

    @Test
    void anUnreadableDirectoryStillNamesTheBuildFile() throws Exception {
        Path tree = this.root.resolve("hidden");
        Files.createDirectories(tree);
        Files.writeString(tree.resolve("pom.xml"), "<project><artifactId>hidden</artifactId></project>");
        Files.setPosixFilePermissions(tree, java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE,
                java.nio.file.attribute.PosixFilePermission.OWNER_WRITE));
        try {
            ApplicationRead read = sources().read(new ApplicationLocator(tree.toString()));
            assertThat(read.ready()).isTrue();
            assertThat(read.survey().entryPoints()).isEmpty();
        }
        finally {
            Files.setPosixFilePermissions(tree, java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE,
                    java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE));
        }
    }

    @Test
    void aDirectoryOutsideTheRootsAndALinkThatLeavesTheTreeAreRefused() throws Exception {
        Path allowed = this.root.resolve("allowed");
        Path outside = this.root.resolve("outside");
        Files.createDirectories(allowed);
        Files.createDirectories(outside);
        writePom(outside, "outside");
        ApplicationSources confined = confined(this.root.resolve("sandbox"), List.of(allowed));
        assertThat(confined.read(new ApplicationLocator(outside.toString())).waiting())
                .isEqualTo("The application directory is outside the allowed roots");

        Path tree = allowed.resolve("linked");
        writePom(tree, "linked");
        Path secret = this.root.resolve("secret");
        Files.createDirectories(secret);
        Files.writeString(secret.resolve("pom.xml"), "<project><artifactId>secret</artifactId></project>");
        Files.createSymbolicLink(tree.resolve("escape"), secret);
        assertThat(confined.read(new ApplicationLocator(tree.toString())).waiting())
                .isEqualTo("A symbolic link leaves the application tree");

        Path inside = allowed.resolve("inside");
        writePom(inside, "inside");
        Files.createSymbolicLink(inside.resolve("self"), inside.resolve("pom.xml"));
        assertThat(confined.read(new ApplicationLocator(inside.toString())).ready()).isTrue();

        Path broken = allowed.resolve("broken");
        writePom(broken, "broken");
        Files.createSymbolicLink(broken.resolve("gone"), broken.resolve("missing"));
        assertThat(confined.read(new ApplicationLocator(broken.toString())).waiting())
                .isEqualTo("A symbolic link leaves the application tree");

        ApplicationSources none = new ApplicationSources(this.root.resolve("cache"), this.root.resolve("sandbox"), null,
                ApplicationSources::resolve, Duration.ofSeconds(60), 32);
        writePom(this.root.resolve("tmp-tree"), "tmp");
        assertThat(none.read(new ApplicationLocator(this.root.resolve("tmp-tree").toString())).ready()).isTrue();
        assertThat(ApplicationSources.escapes(this.root.resolve("missing-tree"))).isTrue();

        assertThatThrownBy(() -> confined.directory(outside.toString()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The application directory is outside the allowed roots");
        assertThatThrownBy(() -> confined.directory(tree.toString()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A symbolic link leaves the application tree");
        assertThat(confined.directory(inside.toString())).isEqualTo(inside);
        assertThatThrownBy(() -> sources().directory(this.root.resolve("missing").toString()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The application directory is not there");
        assertThatThrownBy(() -> sources().directory(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No application was named");
        assertThatThrownBy(() -> sources().directory("git@github.com:acme/shop.git"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A private repository is not cloned");
        assertThatThrownBy(() -> sources().directory((String) null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No application was named");
        assertThatThrownBy(() -> sources().directory(null, (url, dest) -> null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No application was named");
    }

    @Test
    void aHostThatIsNotPublicIsNotCloned() throws Exception {
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("8.8.8.8"))).isTrue();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("127.0.0.1"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("10.0.0.1"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("169.254.1.1"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("0.0.0.0"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("224.0.0.1"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("100.64.0.1"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("100.63.0.1"))).isTrue();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("100.128.0.1"))).isTrue();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("0.1.2.3"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("240.0.0.1"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("::1"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("fd12:3456:789a::1"))).isFalse();
        assertThat(ApplicationSources.publicAddress(InetAddress.getByName("2001:db8::1"))).isTrue();
        assertThat(ApplicationSources.resolve("localhost")).isNotEmpty();

        ApplicationSources reader = new ApplicationSources(this.root.resolve("cache"), this.root, List.of(), host -> {
            if (host.equals("private.example")) {
                return new InetAddress[] { InetAddress.getByName("10.0.0.1") };
            }
            if (host.equals("mixed.example")) {
                return new InetAddress[] { InetAddress.getByName("8.8.8.8"), InetAddress.getByName("127.0.0.1") };
            }
            if (host.equals("empty.example")) {
                return new InetAddress[0];
            }
            if (host.equals("null.example")) {
                return null;
            }
            if (host.equals("missing.example")) {
                throw new UnknownHostException(host);
            }
            return new InetAddress[] { InetAddress.getByName("8.8.8.8") };
        }, Duration.ofSeconds(60), 32, (url, dest) -> "cloned");

        assertThat(reader.read(ApplicationLocator.parse("https://private.example/widget.git")).waiting())
                .contains("not a public address");
        assertThat(reader.read(ApplicationLocator.parse("https://mixed.example/widget.git")).waiting())
                .contains("not a public address");
        assertThat(reader.read(ApplicationLocator.parse("https://empty.example/widget.git")).waiting())
                .contains("not a public address");
        assertThat(reader.read(ApplicationLocator.parse("https://null.example/widget.git")).waiting())
                .contains("not a public address");
        assertThat(reader.read(ApplicationLocator.parse("https://missing.example/widget.git")).waiting())
                .contains("not a public address");
        assertThat(reader.read(ApplicationLocator.parse("https:///widget")).waiting()).contains("not a public address");
        assertThat(reader.read(new ApplicationLocator("https:// /widget")).waiting()).contains("not a public address");
        assertThat(reader.read(new ApplicationLocator("https://%20/widget")).waiting()).contains("not a public address");
        assertThat(reader.read(new ApplicationLocator("https://[")).waiting()).contains("not a public address");
        assertThat(reader.read(ApplicationLocator.parse("https://example.com/widget.git")).waiting())
                .isEqualTo("cloned");
        assertThatThrownBy(() -> reader.directory("https://private.example/widget.git"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a public address");
        assertThatThrownBy(() -> reader.directory("https://example.com/widget.git"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("cloned");
    }

    @Test
    void aCloneKeepsOnlyTheAllowlistedEnvironmentAndTheCacheDropsTheOldest() throws Exception {
        Map<String, String> environment = new LinkedHashMap<>();
        environment.put("PATH", "/bin");
        environment.put("HOME", "/home/factory");
        environment.put("GIT_ASKPASS", "steal");
        environment.put("AWS_SECRET_ACCESS_KEY", "secret");
        ApplicationSources.confine(environment);
        assertThat(environment).containsEntry("PATH", "/bin").containsEntry("HOME", "/home/factory")
                .containsEntry("GIT_TERMINAL_PROMPT", "0")
                .doesNotContainKeys("GIT_ASKPASS", "AWS_SECRET_ACCESS_KEY");
        Map<String, String> empty = new LinkedHashMap<>();
        ApplicationSources.confine(empty);
        assertThat(empty).containsOnlyKeys("GIT_TERMINAL_PROMPT");

        Path cache = this.root.resolve("trim");
        Path older = cache.resolve("older.git");
        Path newer = cache.resolve("newer.git");
        Files.createDirectories(older);
        Files.writeString(older.resolve("pom.xml"), "<project><artifactId>older</artifactId></project>");
        Files.createDirectories(newer);
        Files.writeString(newer.resolve("pom.xml"), "<project><artifactId>newer</artifactId></project>");
        older.toFile().setLastModified(1_000L);
        newer.toFile().setLastModified(2_000L);
        ApplicationSources reader = new ApplicationSources(cache, this.root, List.of(),
                host -> new InetAddress[] { InetAddress.getByName("8.8.8.8") }, Duration.ofSeconds(60), 1,
                (url, dest) -> {
                    try {
                        Files.createDirectories(dest);
                        Files.writeString(dest.resolve("pom.xml"),
                                "<project><artifactId>fresh</artifactId></project>");
                    }
                    catch (java.io.IOException ex) {
                        return "The public repository could not be cloned";
                    }
                    return null;
                });
        assertThat(reader.read(ApplicationLocator.parse("https://example.com/fresh.git")).survey().name())
                .isEqualTo("fresh");
        assertThat(cache.resolve("fresh.git")).isDirectory();
        assertThat(older).doesNotExist();
        assertThat(reader.directory("https://example.com/fresh.git")).isEqualTo(cache.resolve("fresh.git"));

        ApplicationSources cloner = publicSources((url, dest) -> {
            try {
                Files.createDirectories(dest);
                return null;
            }
            catch (java.io.IOException ex) {
                return "The public repository could not be cloned";
            }
        });
        Path cloned = cloner.directory("https://example.com/shop.git");
        assertThat(cloned).isDirectory();
        assertThat(cloner.directory("https://example.com/shop.git")).isEqualTo(cloned);

        Path unnamed = this.root.resolve("unnamed-cache");
        ApplicationSources slash = publicSources(unnamed, (url, dest) -> {
            try {
                Files.createDirectories(dest);
                Files.writeString(dest.resolve("pom.xml"), "<project><artifactId>slash</artifactId></project>");
            }
            catch (java.io.IOException ex) {
                return "The public repository could not be cloned";
            }
            return null;
        });
        assertThat(slash.read(ApplicationLocator.parse("https://example.com/")).survey().name()).isEqualTo("slash");
        assertThat(unnamed.resolve("application")).isDirectory();

        Path missingCache = this.root.resolve("missing-cache");
        ApplicationSources absent = publicSources(missingCache, (url, dest) -> null);
        assertThat(absent.read(ApplicationLocator.parse("https://example.com/absent.git")).waiting())
                .isEqualTo("The tree has no recognized build file");

        assertThat(sources().insideRoots(this.root.resolve("missing-real"))).isFalse();

        Path stubborn = this.root.resolve("stubborn");
        Path stuck = stubborn.resolve("stuck.git");
        Path kept = stubborn.resolve("kept.git");
        Files.createDirectories(stuck);
        Files.writeString(stuck.resolve("pom.xml"), "<project><artifactId>stuck</artifactId></project>");
        Files.createDirectories(kept);
        Files.writeString(kept.resolve("pom.xml"), "<project><artifactId>kept</artifactId></project>");
        stuck.toFile().setLastModified(1_000L);
        kept.toFile().setLastModified(2_000L);
        Files.setPosixFilePermissions(stuck, java.util.Set.of());
        ApplicationSources trim = new ApplicationSources(stubborn, this.root, List.of(),
                host -> new InetAddress[] { InetAddress.getByName("8.8.8.8") }, Duration.ofSeconds(60), 1,
                (url, dest) -> {
                    try {
                        Files.createDirectories(dest);
                        Files.writeString(dest.resolve("pom.xml"),
                                "<project><artifactId>fresh</artifactId></project>");
                    }
                    catch (java.io.IOException ex) {
                        return "The public repository could not be cloned";
                    }
                    return null;
                });
        try {
            assertThat(trim.read(ApplicationLocator.parse("https://example.com/fresh.git")).survey().name())
                    .isEqualTo("fresh");
        }
        finally {
            Files.setPosixFilePermissions(stuck, java.util.Set.of(
                    java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE,
                    java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE));
        }

        Path sealed = this.root.resolve("sealed-cache");
        Path sealedOld = sealed.resolve("old.git");
        Path sealedNew = sealed.resolve("new.git");
        Files.createDirectories(sealedOld);
        Files.writeString(sealedOld.resolve("pom.xml"), "<project><artifactId>old</artifactId></project>");
        Files.createDirectories(sealedNew);
        Files.writeString(sealedNew.resolve("pom.xml"), "<project><artifactId>new</artifactId></project>");
        sealedOld.toFile().setLastModified(1_000L);
        sealedNew.toFile().setLastModified(2_000L);
        Files.setPosixFilePermissions(sealedOld, java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE));
        ApplicationSources sealedTrim = new ApplicationSources(sealed, this.root, List.of(),
                host -> new InetAddress[] { InetAddress.getByName("8.8.8.8") }, Duration.ofSeconds(60), 1,
                (url, dest) -> {
                    try {
                        Files.createDirectories(dest);
                        Files.writeString(dest.resolve("pom.xml"),
                                "<project><artifactId>fresh</artifactId></project>");
                    }
                    catch (java.io.IOException ex) {
                        return "The public repository could not be cloned";
                    }
                    return null;
                });
        try {
            assertThat(sealedTrim.read(ApplicationLocator.parse("https://example.com/later.git")).survey().name())
                    .isEqualTo("fresh");
        }
        finally {
            Files.setPosixFilePermissions(sealedOld, java.util.Set.of(
                    java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE,
                    java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE));
        }
    }

    private ApplicationSources sources() {
        return confined(this.root, List.of());
    }

    private ApplicationSources confined(Path sandbox, List<Path> roots) {
        return new ApplicationSources(this.root.resolve("cache"), sandbox, roots, ApplicationSources::resolve,
                Duration.ofSeconds(60), 32);
    }

    private ApplicationSources publicSources(ApplicationSources.Clone clone) {
        return publicSources(this.root.resolve("cache"), clone);
    }

    private ApplicationSources publicSources(Path cache, ApplicationSources.Clone clone) {
        return new ApplicationSources(cache, this.root, List.of(),
                host -> new InetAddress[] { InetAddress.getByName("8.8.8.8") }, Duration.ofSeconds(60), 32, clone);
    }

    private static int command(Path directory, String... command) throws Exception {
        Process process = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true).start();
        process.getInputStream().readAllBytes();
        return process.waitFor();
    }
}
