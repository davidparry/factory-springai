package com.davidparry.factory.specmcp.project.runner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.project.ProjectInspector;
import com.davidparry.factory.specmcp.project.RunSettings;
import com.davidparry.factory.specmcp.project.ToolPath;
import com.davidparry.factory.specmcp.project.Unit;

import static org.assertj.core.api.Assertions.assertThat;

class ContainerBuildTest {

    @TempDir
    Path dir;

    @Test
    @Timeout(180)
    @EnabledIf("dockerAndMavenImage")
    void aBaselineFetchThenAnOfflineMavenRunUsesTheCheckoutCache() throws IOException {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>com.shop</groupId>
                  <artifactId>shop</artifactId>
                  <version>1</version>
                  <properties>
                    <maven.compiler.release>25</maven.compiler.release>
                    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
                  </properties>
                  <dependencies>
                    <dependency>
                      <groupId>org.junit.jupiter</groupId>
                      <artifactId>junit-jupiter</artifactId>
                      <version>5.11.4</version>
                      <scope>test</scope>
                    </dependency>
                  </dependencies>
                  <build>
                    <plugins>
                      <plugin>
                        <groupId>org.apache.maven.plugins</groupId>
                        <artifactId>maven-surefire-plugin</artifactId>
                        <version>3.5.2</version>
                      </plugin>
                      <plugin>
                        <groupId>org.apache.maven.plugins</groupId>
                        <artifactId>maven-compiler-plugin</artifactId>
                        <version>3.14.0</version>
                      </plugin>
                    </plugins>
                  </build>
                </project>
                """);
        Files.createDirectories(root.resolve("src/main/java/com/shop"));
        Files.writeString(root.resolve("src/main/java/com/shop/Cart.java"),
                "package com.shop;\npublic class Cart { public int size() { return 0; } }\n");
        Files.createDirectories(root.resolve("src/test/java/com/shop"));
        Files.writeString(root.resolve("src/test/java/com/shop/CartTest.java"), """
                package com.shop;
                import org.junit.jupiter.api.Test;
                import static org.junit.jupiter.api.Assertions.assertEquals;
                class CartTest {
                    @Test
                    void empty() { assertEquals(0, new Cart().size()); }
                }
                """);
        Map<String, String> environment = new HashMap<>();
        environment.put("PATH", System.getenv().getOrDefault("PATH", "/usr/bin:/bin"));
        environment.put("HOME", System.getenv().getOrDefault("HOME", root.toString()));
        RunSettings settings = new RunSettings(true, Duration.ofMinutes(3), environment, RunSettings.DOCKER);
        Unit unit = new ProjectInspector(root, settings).inspect().unit(".");
        assertThat(unit.build().runnable()).isTrue();

        TestRunner runner = new TestRunner(root, settings, Processes.system(), Clock.systemUTC());
        Map<String, Object> first = runner.run(unit);
        assertThat(first).containsEntry("status", "passed").containsEntry("tests", 1);
        assertThat(root.resolve(".spec/deps/stamp")).exists();
        assertThat(root.resolve(".spec/deps/m2")).isDirectory();

        Map<String, Object> second = runner.run(unit);
        assertThat(second).containsEntry("status", "passed").containsEntry("tests", 1);

        Map<String, Object> verified = runner.run(unit, true);
        assertThat(verified).containsEntry("status", "passed").containsEntry("tests", 1)
            .containsEntry("command", "mvn -B -fae clean verify");
    }

    static boolean dockerAndMavenImage() {
        try {
            Map<String, String> environment = Map.of("PATH", System.getenv().getOrDefault("PATH", "/usr/bin:/bin"));
            if (new ToolPath(environment).find("docker").isEmpty()) {
                return false;
            }
            Process inspect = new ProcessBuilder("docker", "image", "inspect", Sandbox.MAVEN_IMAGE)
                .redirectErrorStream(true).start();
            return inspect.waitFor() == 0;
        }
        catch (Exception ex) {
            return false;
        }
    }
}
