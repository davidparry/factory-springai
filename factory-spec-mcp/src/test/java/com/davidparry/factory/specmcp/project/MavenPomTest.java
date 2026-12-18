package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class MavenPomTest {

    private static final String ROOT = """
            <project xmlns="http://maven.apache.org/POM/4.0.0">
              <parent>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-starter-parent</artifactId>
                <version>4.2.0</version>
              </parent>
              <groupId>com.shop</groupId>
              <artifactId>shop</artifactId>
              <version>1.0.0</version>
              <packaging>pom</packaging>
              <properties>
                <java.version>25</java.version>
                <cucumber.version>8.0.4</cucumber.version>
              </properties>
              <modules>
                <module>core</module>
              </modules>
              <dependencyManagement>
                <dependencies>
                  <dependency>
                    <groupId>io.cucumber</groupId>
                    <artifactId>cucumber-bom</artifactId>
                    <version>${cucumber.version}</version>
                    <type>pom</type>
                    <scope>import</scope>
                  </dependency>
                  <dependency>
                    <groupId>com.shop</groupId>
                    <artifactId>shop-api</artifactId>
                    <version>${project.version}</version>
                  </dependency>
                </dependencies>
              </dependencyManagement>
              <dependencies>
                <dependency>
                  <groupId>org.projectlombok</groupId>
                  <artifactId>lombok</artifactId>
                </dependency>
              </dependencies>
            </project>
            """;

    private static final String CORE = """
            <project>
              <parent>
                <groupId>com.shop</groupId>
                <artifactId>shop</artifactId>
                <version>1.0.0</version>
              </parent>
              <artifactId>core</artifactId>
              <dependencies>
                <dependency>
                  <groupId>org.springframework.boot</groupId>
                  <artifactId>spring-boot-starter-test</artifactId>
                  <scope>test</scope>
                </dependency>
                <dependency>
                  <groupId>com.shop</groupId>
                  <artifactId>shop-api</artifactId>
                  <version>${project.version}</version>
                </dependency>
                <dependency>
                  <groupId>io.cucumber</groupId>
                  <artifactId>cucumber-java</artifactId>
                  <version>${unknown.version}</version>
                  <scope>test</scope>
                </dependency>
              </dependencies>
            </project>
            """;

    @TempDir
    Path dir;

    @Test
    void aPomIsReadWithoutItsDoctypeOrNamespace() {
        MavenPom pom = MavenPom.parse(ROOT).orElseThrow();
        assertThat(pom.version()).isEqualTo("1.0.0");
        assertThat(pom.packaging()).isEqualTo("pom");
        assertThat(pom.parent()).isEqualTo(new MavenPom.Parent("org.springframework.boot:spring-boot-starter-parent",
                "4.2.0"));
        assertThat(pom.properties()).containsEntry("java.version", "25");
        assertThat(pom.modules()).containsExactly("core");
        assertThat(pom.managed()).hasSize(2);
        assertThat(pom.platforms()).extracting(Dependency::coordinate)
            .containsExactly("org.springframework.boot:spring-boot-starter-parent", "io.cucumber:cucumber-bom");
        assertThat(MavenPom.parse("<project>")).isEmpty();
        assertThat(MavenPom.parse("<!DOCTYPE project [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><project>&x;</project>"))
            .isEmpty();
        assertThat(MavenPom.parse("<project/>").orElseThrow().platforms()).isEmpty();
    }

    @Test
    void aModuleReadsTheBuildRootsPropertiesPlatformsAndDependenciesBeneathItsOwn() {
        Disk disk = new Disk(this.dir).file("pom.xml", ROOT).file("core/pom.xml", CORE);
        Declared declared = MavenPom.declared(disk.tree(), "core", ".");
        assertThat(declared.files()).containsExactly("core/pom.xml", "pom.xml");
        assertThat(declared.aggregator()).isFalse();
        assertThat(declared.properties()).containsEntry("java.version", "25").containsEntry("project.version", "1.0.0");
        assertThat(declared.dependencies()).extracting(Dependency::evidence).containsExactly(
                "com.shop:shop (parent) 1.0.0",
                "org.springframework.boot:spring-boot-starter-parent (parent) 4.2.0, inherited from pom.xml",
                "io.cucumber:cucumber-bom (import) 8.0.4, inherited from pom.xml",
                "org.projectlombok:lombok, managed by com.shop:shop 1.0.0",
                "org.springframework.boot:spring-boot-starter-test (test), managed by com.shop:shop 1.0.0",
                "com.shop:shop-api 1.0.0",
                "io.cucumber:cucumber-java (test) ${unknown.version}");
        Declared root = MavenPom.declared(disk.tree(), ".", ".");
        assertThat(root.aggregator()).isTrue();
        assertThat(root.modules()).containsExactly("core");
        assertThat(root.files()).containsExactly("pom.xml");
    }

    @Test
    void aPomWithoutAParentNamesItsOwnDependencyManagementAndABrokenPomDeclaresNothing() {
        Disk disk = new Disk(this.dir)
            .file("pom.xml", "<project><dependencies><dependency><groupId>junit</groupId><artifactId>junit</artifactId>"
                    + "</dependency></dependencies></project>")
            .file("broken/pom.xml", "<project>").file("orphan/pom.xml", CORE);
        assertThat(MavenPom.declared(disk.tree(), ".", ".").dependencies()).extracting(Dependency::evidence)
            .containsExactly("junit:junit, managed by the build's dependency management");
        Declared broken = MavenPom.declared(disk.tree(), "broken", ".");
        assertThat(broken.dependencies()).isEmpty();
        assertThat(broken.files()).containsExactly("broken/pom.xml");
        assertThat(broken.buildText()).isEqualTo("<project>");
        new Disk(this.dir).file("pom.xml", "<project>");
        assertThat(MavenPom.declared(disk.tree(), "orphan", ".").properties()).containsEntry("project.version", "1.0.0");
    }

    @Test
    void aPropertyIsPutInWhereTheBuildDefinesIt() {
        assertThat(MavenPom.resolve(null, Map.of())).isNull();
        assertThat(MavenPom.resolve("${a}-${b}", Map.of("a", "1"))).isEqualTo("1-${b}");
        assertThat(MavenPom.resolve("$\\{a}", Map.of("a", "1"))).isEqualTo("$\\{a}");
    }
}
