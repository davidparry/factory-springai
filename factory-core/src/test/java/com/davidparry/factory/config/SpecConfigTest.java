package com.davidparry.factory.config;

import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.adapter.agent.SpecJar;
import com.davidparry.factory.adapter.agent.SpecSessions;
import com.davidparry.factory.adapter.agent.StdioSpecClient;

import static org.assertj.core.api.Assertions.assertThat;

class SpecConfigTest {

    @TempDir
    private Path checkout;

    @Test
    void theBeanStartsEachCheckoutsServerFromTheJarTheSettingNames() {
        try (SpecSessions sessions = new SpecConfig().specSessions(
                new SpecProperties("classpath:spec/no-such-server.jar", Duration.ofMinutes(1)),
                new TestRunProperties(null, null, null))) {
            assertThat(sessions.require(this.checkout)).hasValueSatisfying(reason -> assertThat(reason)
                    .startsWith("The spec MCP server jar classpath:spec/no-such-server.jar is not there"));
        }
    }

    @Test
    void noJarIsTheBundledOneAndAnIdlePeriodThatIsNotPositiveIsTenMinutes() {
        SpecProperties defaults = new SpecProperties(SpecJar.BUNDLED, Duration.ofMinutes(10));

        assertThat(new SpecProperties(null, null)).isEqualTo(defaults);
        assertThat(new SpecProperties(" ", Duration.ZERO)).isEqualTo(defaults);
        assertThat(new SpecProperties(SpecJar.BUNDLED, Duration.ofSeconds(-1))).isEqualTo(defaults);
        assertThat(new SpecProperties(" /opt/factory-spec-mcp.jar ", Duration.ofSeconds(30)))
                .isEqualTo(new SpecProperties("/opt/factory-spec-mcp.jar", Duration.ofSeconds(30)));
    }

    @Test
    void testRunsAreOnForFourMinutesUnlessTheSettingsSayOtherwise() {
        TestRunProperties defaults = new TestRunProperties(true, Duration.ofMinutes(4), "docker");

        assertThat(new TestRunProperties(null, null, null)).isEqualTo(defaults);
        assertThat(new TestRunProperties(true, Duration.ZERO, null)).isEqualTo(defaults);
        assertThat(new TestRunProperties(true, Duration.ofSeconds(-1), "docker")).isEqualTo(defaults);
        assertThat(new TestRunProperties(true, Duration.ofMinutes(4), "podman")).isEqualTo(defaults);
        assertThat(new TestRunProperties(false, Duration.ofMinutes(2), "host").runs())
                .isEqualTo(new StdioSpecClient.Runs(false, Duration.ofMinutes(2), "host"));
        assertThat(defaults.runs()).isEqualTo(new StdioSpecClient.Runs(true, Duration.ofMinutes(4), "docker"));
    }
}
