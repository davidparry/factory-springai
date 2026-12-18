package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class RunSettingsTest {

    @TempDir
    Path dir;

    @Test
    void runsAreOnOnlyWhenAskedForAndGetOnlyTheBuildToolsVariables() {
        RunSettings settings = RunSettings.from(Map.of("SPEC_MCP_RUN_ENABLED", "true", "SPEC_MCP_RUN_TIMEOUT", "90",
                "PATH", "/usr/bin", "JAVA_HOME", "/jdk", "OPENAI_API_KEY", "sk-secret", "GITHUB_TOKEN", "ghp"));
        assertThat(settings.enabled()).isTrue();
        assertThat(settings.timeout()).isEqualTo(Duration.ofSeconds(90));
        assertThat(settings.environment()).containsOnlyKeys("PATH", "JAVA_HOME");
        RunSettings defaults = RunSettings.from(Map.of("SPEC_MCP_RUN_ENABLED", "yes"));
        assertThat(defaults.enabled()).isFalse();
        assertThat(defaults.timeout()).isEqualTo(Duration.ofSeconds(240));
        assertThat(defaults.environment()).isEmpty();
        assertThat(RunSettings.OFF.enabled()).isFalse();
    }

    @Test
    void aToolIsAnExecutableFileOnThePathOrInTheJdk() {
        Disk disk = new Disk(this.dir).executable("bin/mvn", "#!/bin/sh").file("bin/gradle", "not executable")
            .dir("bin/dir").executable("jdk/bin/javac", "#!/bin/sh");
        ToolPath tools = new ToolPath(Map.of("PATH", ":" + disk.root.resolve("bin") + ":", "JAVA_HOME",
                disk.root.resolve("jdk").toString()));
        assertThat(tools.find("mvn")).contains(disk.root.resolve("bin/mvn"));
        assertThat(tools.find("gradle")).isEmpty();
        assertThat(tools.find("dir")).isEmpty();
        assertThat(tools.find("javac")).contains(disk.root.resolve("jdk/bin/javac"));
        assertThat(new ToolPath(Map.of()).find("mvn")).isEmpty();
    }
}
