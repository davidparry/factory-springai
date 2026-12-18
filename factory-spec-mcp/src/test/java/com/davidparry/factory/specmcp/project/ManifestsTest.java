package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class ManifestsTest {

    private static final Signatures SIGNATURES = Signatures.load();

    @TempDir
    Path dir;

    private Declared declared(Disk disk, String ecosystem, String unit) {
        return Manifests.declared(disk.tree(), SIGNATURES.ecosystem(ecosystem).orElseThrow(), unit, unit);
    }

    @Test
    void packageJsonDeclaresEachSectionsPackagesAndItsWorkspaces() {
        Disk disk = new Disk(this.dir).file("package.json", """
                {"dependencies": {"react": "^19.0.0"}, "devDependencies": {"jest": "^30.0.0", "odd": {}},
                 "workspaces": ["packages/*", 3]}
                """).file("web/package.json", "{\"workspaces\": {\"packages\": [\"apps/*\"]}}")
            .file("broken/package.json", "{");
        Declared root = declared(disk, "npm", ".");
        assertThat(root.dependencies()).extracting(Dependency::evidence)
            .containsExactly("react (dependencies) ^19.0.0", "jest (devDependencies) ^30.0.0", "odd (devDependencies)");
        assertThat(root.modules()).containsExactly("packages/*");
        assertThat(root.files()).containsExactly("package.json");
        assertThat(declared(disk, "npm", "web").modules()).containsExactly("apps/*");
        assertThat(declared(disk, "npm", "broken").dependencies()).isEmpty();
    }

    @Test
    void patternManifestsNameOneDependencyPerMatchInTheFilesTheyList() {
        Disk disk = new Disk(this.dir).file("requirements.txt", "pytest>=8\nbehave\n# comment\n")
            .file("pyproject.toml", "[project]\ndependencies = [\"pytest-bdd>=7\", \"requests\"]\n")
            .file("notes.txt", "flask\n");
        Declared python = declared(disk, "python", ".");
        assertThat(python.dependencies()).extracting(Dependency::coordinate).contains("pytest", "behave", "pytest-bdd",
                "requests").doesNotContain("flask");
        assertThat(python.files()).containsExactly("pyproject.toml", "requirements.txt");
        assertThat(python.buildText()).contains("behave");
    }

    @Test
    void dotnetProjectsAreMatchedByGlob() {
        Disk disk = new Disk(this.dir).file("Shop.Tests.csproj", """
                <Project><ItemGroup><PackageReference Include="xunit" Version="2.9.0" />
                <PackageReference Include="Reqnroll.xUnit" Version="2.0.0" /></ItemGroup></Project>
                """);
        assertThat(declared(disk, "dotnet", ".").dependencies()).extracting(Dependency::coordinate)
            .containsExactly("xunit", "Reqnroll.xUnit");
    }

    @Test
    void mavenAndGradleUnitsAreReadByTheirOwnReaders() {
        Disk disk = new Disk(this.dir).file("pom.xml", "<project><packaging>pom</packaging></project>")
            .file("app/build.gradle", "dependencies { testImplementation 'junit:junit:4.13.2' }");
        assertThat(declared(disk, "maven", ".").aggregator()).isTrue();
        assertThat(declared(disk, "gradle", "app").dependencies()).extracting(Dependency::coordinate)
            .containsExactly("junit:junit");
    }

    @Test
    void aDependencyMatchesByCoordinateOrGroupAndReadsAsEvidence() {
        Dependency starter = new Dependency("org.springframework.boot:spring-boot-starter-test", "test", null,
                "managed by x");
        assertThat(starter.matches("org.springframework.boot:*")).isTrue();
        assertThat(starter.matches("org.springframework:*")).isFalse();
        assertThat(starter.matches("ORG.springframework.boot:spring-boot-starter-test")).isTrue();
        assertThat(starter.matches("junit:junit")).isFalse();
        assertThat(starter.evidence()).isEqualTo("org.springframework.boot:spring-boot-starter-test (test), managed by x");
        assertThat(new Dependency("pytest", null, "8.0", null).evidence()).isEqualTo("pytest 8.0");
        assertThat(new Dependency("pytest", null, null, null).evidence()).isEqualTo("pytest");
    }
}
