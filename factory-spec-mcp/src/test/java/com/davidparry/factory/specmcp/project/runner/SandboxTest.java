package com.davidparry.factory.specmcp.project.runner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.project.ProjectInspector;
import com.davidparry.factory.specmcp.project.RunSettings;
import com.davidparry.factory.specmcp.project.Signatures;
import com.davidparry.factory.specmcp.project.Unit;

import static org.assertj.core.api.Assertions.assertThat;

class SandboxTest {

    @TempDir
    Path dir;

    @Test
    void aMavenRunIsAHardenedOfflineContainerAndTheFetchMayUseTheNetwork() throws IOException {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("pom.xml"), "<project/>");
        Unit unit = unit(root);
        Path docker = Path.of("/usr/bin/docker");
        String user = Sandbox.user(root);
        List<String> shown = List.of("mvnw", "-B", "-fae", "-Dmaven.test.failure.ignore=true", "clean", "test");

        List<String> run = Sandbox.launch(docker, root, root, Sandbox.offline(unit, shown), Sandbox.image(unit), false,
                "factory-spec-1", user);
        assertThat(run).containsExactly("/usr/bin/docker", "run", "--rm", "--name", "factory-spec-1", "--network",
                "none", "--user", user, "--cpus", "2", "--memory", "2g", "--pids-limit", "256", "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges", "--tmpfs", "/tmp:rw,exec,nosuid,size=256m", "-v", root + ":/work",
                "-w", "/work", "-e", "HOME=/work/.spec/deps/home", "-e", "GRADLE_USER_HOME=/work/.spec/deps/gradle",
                "--entrypoint", "/bin/sh", Sandbox.MAVEN_IMAGE, "-c",
                "mkdir -p /work/.spec/deps/home /work/.spec/deps/m2 /work/.spec/deps/gradle && "
                        + "./mvnw -o -Dmaven.repo.local=/work/.spec/deps/m2 -B -fae -Dmaven.test.failure.ignore=true "
                        + "clean test");
        assertThat(Sandbox.launch(docker, root, root, Sandbox.fetch(unit, shown, "abc"), Sandbox.image(unit), true,
                "factory-spec-2", user)).contains("--network", "bridge").last().asString()
            .contains("./mvnw -Dmaven.repo.local=/work/.spec/deps/m2 -B -fae -Dmaven.test.failure.ignore=true clean test")
            .contains("printf '%s\\n' 'abc' > /work/.spec/deps/stamp");
        assertThat(Sandbox.kill(docker, "factory-spec-1")).containsExactly("/usr/bin/docker", "kill", "factory-spec-1");
        assertThat(Sandbox.name()).startsWith("factory-spec-");
    }

    @Test
    void aNestedGradleUnitUsesTheGradleImageAndTheModuleDirectory() throws IOException {
        Path root = this.dir.toRealPath();
        Files.createDirectories(root.resolve("services/lib"));
        Files.writeString(root.resolve("services/lib/build.gradle"), "plugins { id 'java' }\n");
        Files.writeString(root.resolve("services/settings.gradle"), "include('lib')\n");
        Unit lib = new Unit("services/lib", "services/lib", Signatures.load().ecosystem("gradle").orElseThrow(),
                new Unit.Build("services/lib/build.gradle", "services", "gradle", "gradle", List.of()),
                unit(root).code(), List.of(), unit(root).paths(), List.of(), List.of(), true);
        List<String> shown = List.of("gradle", "-p", "lib", "clean", "test", "--continue", "--console=plain",
                "--no-daemon", "--no-build-cache");

        assertThat(Sandbox.image(lib)).isEqualTo(Sandbox.GRADLE_IMAGE);
        assertThat(Sandbox.offline(lib, shown)).endsWith(
                "gradle -p lib clean test --continue --console=plain --no-daemon --no-build-cache --offline");
        assertThat(Sandbox.offline(lib, List.of("gradlew", "clean", "test"))).contains("./gradlew clean test --offline");
        assertThat(Sandbox.fetch(lib, shown, "s")).contains("gradle -p lib --console=plain --no-daemon testClasses");
        assertThat(Sandbox.fetch(lib, List.of("gradle", "-p", "lib", "clean", "check", "--console=plain",
                "--no-daemon", "--no-build-cache"), "s"))
            .contains("gradle -p lib --console=plain --no-daemon check -x test");
        assertThat(Sandbox.launch(Path.of("docker"), root, root.resolve("services"), "true", Sandbox.GRADLE_IMAGE,
                false, "n", "1:1")).contains("-w", "/work/services");
    }

    @Test
    void aMavenModuleFetchKeepsTheReactorSelection() throws IOException {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("pom.xml"), "<project/>");
        Unit unit = unit(root);
        List<String> shown = List.of("mvn", "-B", "-fae", "-Dmaven.test.failure.ignore=true", "-pl", "app", "-am",
                "clean", "test");
        assertThat(Sandbox.fetch(unit, shown, "h")).contains("mvn -Dmaven.repo.local=/work/.spec/deps/m2 -B -fae "
                + "-Dmaven.test.failure.ignore=true -pl app -am clean test");
        assertThat(Sandbox.offline(unit, shown)).contains("mvn -o -Dmaven.repo.local=/work/.spec/deps/m2 -B");
        assertThat(Sandbox.fetch(unit, List.of("mvn", "-B", "-fae", "-pl", "app", "-am", "clean", "verify"), "h"))
            .contains("mvn -Dmaven.repo.local=/work/.spec/deps/m2 -Dmaven.test.failure.ignore=true -B -fae -pl app -am clean verify");
    }

    @Test
    void theCacheStampFollowsTheBuildFilesAndAMissingStampIsAMiss() throws IOException {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("pom.xml"), "<project/>");
        Files.createDirectories(root.resolve("target"));
        Files.writeString(root.resolve("target/pom.xml"), "ignored");
        Files.createDirectories(root.resolve(".spec/deps"));
        String stamp = Sandbox.stamp(root);
        assertThat(stamp).hasSize(64);
        assertThat(Sandbox.cached(root, stamp)).isFalse();
        Files.writeString(root.resolve(Sandbox.STAMP), stamp + "\n");
        assertThat(Sandbox.cached(root, stamp)).isTrue();
        Files.writeString(root.resolve("pom.xml"), "<project><artifactId>x</artifactId></project>");
        assertThat(Sandbox.stamp(root)).isNotEqualTo(stamp);
        Files.writeString(root.resolve("mvnw"), "#!/bin/sh\n");
        Files.createDirectories(root.resolve(".mvn/wrapper"));
        Files.writeString(root.resolve(".mvn/wrapper/maven-wrapper.properties"), "distributionUrl=x\n");
        Files.writeString(root.resolve("build.gradle"), "");
        Files.writeString(root.resolve("build.gradle.kts"), "");
        Files.writeString(root.resolve("settings.gradle"), "");
        Files.writeString(root.resolve("settings.gradle.kts"), "");
        Files.writeString(root.resolve("gradle.properties"), "");
        Files.writeString(root.resolve("gradlew"), "");
        Files.createDirectories(root.resolve("gradle/wrapper"));
        Files.writeString(root.resolve("gradle/wrapper/gradle-wrapper.properties"), "");
        Files.createDirectories(root.resolve("gradle"));
        Files.writeString(root.resolve("gradle/libs.versions.toml"), "");
        assertThat(Sandbox.stamp(root)).isNotEqualTo(stamp);
        assertThat(Sandbox.stamp(root.resolve("missing"))).isEmpty();
        Path named = root.resolve("target");
        Files.createDirectories(named);
        Files.writeString(named.resolve("pom.xml"), "<project/>");
        assertThat(Sandbox.stamp(named)).hasSize(64);
    }

    private Unit unit(Path root) throws IOException {
        Files.createDirectories(root.resolve("src/main/java/com/shop"));
        Files.writeString(root.resolve("src/main/java/com/shop/Cart.java"), "package com.shop;\npublic class Cart {}\n");
        if (!Files.exists(root.resolve("pom.xml"))) {
            Files.writeString(root.resolve("pom.xml"), "<project/>");
        }
        RunSettings settings = new RunSettings(true, Duration.ofSeconds(30), Map.of("PATH", "/usr/bin"),
                RunSettings.HOST);
        return new ProjectInspector(root, settings).inspect().unit(".");
    }
}
