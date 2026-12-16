package com.davidparry.factory.adapter.pass;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.domain.design.ApplicationSurvey;

import static org.assertj.core.api.Assertions.assertThat;

/** A survey reads the build a tree declares, and a private or unrecognized locator is not opened. */
class ApplicationSourcesTest {

    @TempDir
    Path root;

    @Test
    void aMavenTreeNamesItsBuildLanguageToolchainDependenciesAndEntryPoint() throws IOException {
        Path tree = Files.createDirectories(this.root.resolve("ledger"));
        Files.writeString(tree.resolve("pom.xml"), """
                <project>
                  <artifactId>ledger</artifactId>
                  <properties><java.version>21</java.version></properties>
                  <dependencies>
                    <dependency>
                      <groupId>com.example</groupId>
                      <artifactId>ledger-core</artifactId>
                    </dependency>
                  </dependencies>
                </project>
                """);
        Path source = Files.createDirectories(tree.resolve("src/main/java/com/example/ledger"));
        Files.writeString(source.resolve("LedgerApplication.java"), "class LedgerApplication {\n"
                + "    public static void main(String[] args) {}\n}\n");

        ApplicationSurvey survey = ready(tree.toString());

        assertThat(survey.name()).isEqualTo("ledger");
        assertThat(survey.language()).isEqualTo("Java");
        assertThat(survey.build()).isEqualTo("Maven");
        assertThat(survey.toolchain()).isEqualTo("21");
        assertThat(survey.dependencies()).containsExactly("com.example:ledger-core");
        assertThat(survey.entryPoints()).containsExactly("com.example.ledger.LedgerApplication");
        assertThat(survey.settled("Maven")).isTrue();
        assertThat(survey.settled("ledger-core")).isTrue();
        assertThat(survey.settled("Postgres")).isFalse();
    }

    @Test
    void eachRecognizedManifestIsReadAndSeveralAreJoined() throws IOException {
        Path tree = Files.createDirectories(this.root.resolve("mixed"));
        Files.writeString(tree.resolve("build.gradle.kts"), """
                java { toolchain { languageVersion.set(JavaLanguageVersion.of(21)) } }
                dependencies { implementation("com.example:ledger-core:1.2.0") }
                """);
        Files.writeString(tree.resolve("package.json"), """
                {"name":"ledger-ui","main":"src/index.js","engines":{"node":"22"},
                "dependencies":{"left-pad":"1.0.0"},"devDependencies":{"typescript":"5.0.0"}}
                """);
        Files.writeString(tree.resolve("go.mod"), """
                module example.com/ledger

                go 1.22.0

                require example.com/money v1.2.0
                """);
        Files.writeString(tree.resolve("Cargo.toml"), """
                [package]
                name = "ledger"
                rust-version = "1.78"

                [dependencies]
                serde = "1"
                """);
        Files.writeString(tree.resolve("pyproject.toml"), """
                [project]
                name = "ledger-py"
                requires-python = ">=3.11"
                dependencies = ["httpx>=0.27"]
                """);
        Files.writeString(tree.resolve("ledger.csproj"), """
                <Project><PropertyGroup><TargetFramework>net8.0</TargetFramework></PropertyGroup></Project>
                """);

        ApplicationSurvey survey = ready(tree.toString());

        assertThat(survey.build()).contains("Gradle", "npm", "Go", "Cargo", "Python", ".NET");
        assertThat(survey.language()).contains("Kotlin", "TypeScript", "Go", "Rust", "Python", "C#");
        assertThat(survey.dependencies()).contains("com.example:ledger-core", "left-pad", "typescript",
                "example.com/money", "serde", "httpx>=0.27");
        assertThat(survey.toolchain()).contains("21", "22", "1.22.0", "1.78", ">=3.11", "net8.0");
        assertThat(survey.entryPoints()).contains("src/index.js", "ledger");
    }

    @Test
    void aMissingLocatorAnUnrecognizedTreeAndAPrivateUrlAreNotOpened() throws IOException {
        ApplicationSources sources = new ApplicationSources(this.root.resolve("cache"));

        assertThat(sources.survey(null)).isEqualTo(new ApplicationSources.SurveyResult.Blocked(
                ApplicationSources.NO_APPLICATION));
        assertThat(sources.survey("  ")).isEqualTo(new ApplicationSources.SurveyResult.Blocked(
                ApplicationSources.NO_APPLICATION));
        assertThat(sources.survey(this.root.resolve("missing").toString()))
                .isEqualTo(new ApplicationSources.SurveyResult.Blocked(ApplicationSources.UNRECOGNIZED));
        Files.createDirectories(this.root.resolve("empty"));
        assertThat(sources.survey(this.root.resolve("empty").toString()))
                .isEqualTo(new ApplicationSources.SurveyResult.Blocked(ApplicationSources.UNRECOGNIZED));
        assertThat(sources.survey("git@github.com:example/ledger.git"))
                .isEqualTo(new ApplicationSources.SurveyResult.Blocked(ApplicationSources.PRIVATE));
        assertThat(sources.survey("https://user:token@github.com/example/ledger.git"))
                .isEqualTo(new ApplicationSources.SurveyResult.Blocked(ApplicationSources.PRIVATE));
    }

    @Test
    void aPublicFileUrlIsClonedShallowlyWithoutAToken() throws Exception {
        Path source = Files.createDirectories(this.root.resolve("source"));
        Files.writeString(source.resolve("go.mod"), "module example.com/ledger\n\ngo 1.22.0\n");
        git(source, "init");
        git(source, "add", "go.mod");
        git(source, "-c", "user.email=dev@example.com", "-c", "user.name=Factory", "commit", "-m", "init");
        ApplicationSources sources = new ApplicationSources(this.root.resolve("cache"));

        ApplicationSurvey survey = ready(sources, source.toUri().toString());

        assertThat(survey.name()).isEqualTo("example.com/ledger");
        assertThat(survey.build()).isEqualTo("Go");
        assertThat(survey.toolchain()).isEqualTo("1.22.0");
        ApplicationSurvey again = ready(sources, source.toUri().toString());
        assertThat(again).isEqualTo(survey);
    }

    @Test
    void theCloneCommandClearsCredentialHelpersAndTokenVariables() throws IOException {
        Path home = Files.createDirectories(this.root.resolve("home"));
        Path dest = this.root.resolve("cache").resolve("dest");
        ProcessBuilder builder = ApplicationSources.cloneCommand("https://example.com/ledger.git", dest, home);
        Map<String, String> environment = builder.environment();

        assertThat(builder.command()).contains("credential.helper=", "--depth", "1", "https://example.com/ledger.git");
        assertThat(environment).containsEntry("GIT_TERMINAL_PROMPT", "0")
                .containsEntry("GIT_CONFIG_NOSYSTEM", "1")
                .containsEntry("GIT_CONFIG_GLOBAL", "/dev/null")
                .containsEntry("HOME", home.toString());
        assertThat(environment).doesNotContainKeys("GH_TOKEN", "GITHUB_TOKEN", "GIT_ASKPASS", "SSH_AUTH_SOCK");
    }

    private ApplicationSurvey ready(String locator) {
        return ready(new ApplicationSources(this.root.resolve("cache")), locator);
    }

    private static ApplicationSurvey ready(ApplicationSources sources, String locator) {
        ApplicationSources.SurveyResult outcome = sources.survey(locator);
        assertThat(outcome).isInstanceOf(ApplicationSources.SurveyResult.Ready.class);
        return ((ApplicationSources.SurveyResult.Ready) outcome).survey();
    }

    private static void git(Path directory, String... args) throws Exception {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(directory.toFile());
        builder.environment().put("GIT_CONFIG_NOSYSTEM", "1");
        builder.environment().put("GIT_CONFIG_GLOBAL", "/dev/null");
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        Process process = builder.start();
        assertThat(process.waitFor()).isZero();
    }
}
