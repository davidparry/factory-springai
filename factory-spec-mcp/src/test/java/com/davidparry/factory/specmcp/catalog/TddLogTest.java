package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TddLogTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final Instant NOW = Instant.parse("2026-12-17T10:15:30.456Z");

    private static final Map<String, Object> PASSING = Map.of("tests", 4, "failures", 0L, "errors", "x", "skipped", 1);

    @TempDir
    Path dir;

    Path root;

    @BeforeEach
    void root() throws IOException {
        this.root = this.dir.toRealPath();
    }

    private void write(String content) throws IOException {
        Files.createDirectories(this.root.resolve(".spec"));
        Files.writeString(this.root.resolve(".spec/state.json"), content);
    }

    private Map<String, Object> state() throws IOException {
        return JSON.readValue(Files.readString(this.root.resolve(".spec/state.json")),
                new TypeReference<Map<String, Object>>() {
                });
    }

    @Test
    void aProjectWithoutALogIsAtStartWithNoRuns() {
        Map<String, Object> report = TddLog.report(this.root);
        assertThat(report).containsEntry("phase", "START")
            .containsEntry("lastRun", Map.of("tests", 0L, "failures", 0L, "errors", 0L, "skipped", 0L))
            .containsEntry("refactorLog", List.of()).containsEntry("entries", List.of())
            .containsEntry("instructions", TddLog.INSTRUCTIONS);
        assertThat(report.get("nextStep")).asString().startsWith("No test run is recorded yet");
    }

    @Test
    void theReportShowsTheNewestRunAndTheLatestThreeEntries() throws IOException {
        write("""
                {"instructions": "hand written", "currentSession": "s1", "sessions": {"s1": {"entries": [
                  {"timestamp": "t1", "phase": "RED", "lastRun": {"tests": 1, "failures": 1}},
                  "not an entry",
                  {"timestamp": "t3", "phase": "GREEN", "lastRun": {"tests": 2}},
                  {"timestamp": "t4", "phase": "REFACTOR", "lastRun": {"tests": 2.5}, "refactorLog": ["extract"]}
                ]}}}
                """);
        Map<String, Object> report = TddLog.report(this.root);
        assertThat(report).containsEntry("phase", "REFACTOR").containsEntry("instructions", "hand written")
            .containsEntry("refactorLog", List.of("extract"))
            .containsEntry("lastRun", Map.of("tests", 0L, "failures", 0L, "errors", 0L, "skipped", 0L));
        assertThat(report.get("nextStep")).asString().isEqualTo("The log is at REFACTOR; the next test run records a new phase.");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> entries = (List<Map<String, Object>>) report.get("entries");
        assertThat(entries).extracting(entry -> entry.get("timestamp")).containsExactly(null, "t3", "t4");
        assertThat(entries.get(1).get("lastRun")).isEqualTo(Map.of("tests", 2L, "failures", 0L, "errors", 0L,
                "skipped", 0L));
        write("{\"instructions\": 3, \"entries\": [{\"phase\": \"RED\"}]}");
        assertThat(TddLog.report(this.root)).containsEntry("instructions", TddLog.INSTRUCTIONS);
        assertThat(TddLog.report(this.root).get("nextStep")).asString().startsWith("The last run failed");
        write("{\"entries\": [{\"phase\": \"GREEN\", \"refactorLog\": \"none\"}]}");
        assertThat(TddLog.report(this.root)).containsEntry("refactorLog", List.of())
            .containsEntry("nextStep", "The last run passed: every test is GREEN.");
    }

    @Test
    void aRunStartsTheLogAndEachRunAppendsToTheCurrentSession() throws IOException {
        assertThat(TddLog.record(this.root, PASSING, TddLog.PASSED, NOW)).isEqualTo("GREEN");
        Map<String, Object> first = state();
        assertThat(first).containsKeys("instructions", "currentSession", "sessions");
        String session = (String) first.get("currentSession");
        @SuppressWarnings("unchecked")
        Map<String, Object> started = (Map<String, Object>) ((Map<String, Object>) first.get("sessions")).get(session);
        assertThat(started).containsEntry("startedAt", "2026-12-17T10:15:30Z");
        assertThat(started.get("entries")).asInstanceOf(InstanceOfAssertFactories.LIST).singleElement().isEqualTo(Map.of("timestamp", "2026-12-17T10:15:30Z",
                "phase", "GREEN", "lastRun", Map.of("tests", 4, "failures", 0, "errors", 0, "skipped", 1,
                        "failureDetails", List.of()),
                "refactorLog", List.of(), "attemptLog", List.of()));
        Map<String, Object> failing = Map.of("tests", 4, "failures", 1, "failureDetails", List.of("Cart > pays: boom"));
        assertThat(TddLog.record(this.root, failing, TddLog.FAILED, NOW.plusSeconds(60))).isEqualTo("RED");
        assertThat(TddLog.record(this.root, Map.of(), "no-tests", NOW)).isEqualTo("RED");
        assertThat(TddLog.record(this.root, Map.of(), TddLog.BROKEN, NOW)).isEqualTo("RED");
        assertThat(TddPhase.of(this.root)).isEqualTo("RED");
        Map<String, Object> last = state();
        assertThat(last.get("currentSession")).isEqualTo(session);
        @SuppressWarnings("unchecked")
        Map<String, Object> grown = (Map<String, Object>) ((Map<String, Object>) last.get("sessions")).get(session);
        assertThat(grown.get("entries")).asInstanceOf(InstanceOfAssertFactories.LIST).hasSize(4);
        assertThat(grown).containsEntry("lastActiveAt", "2026-12-17T10:15:30Z");
        assertThat(Files.readString(this.root.resolve(".spec/state.json"))).endsWith("}\n");
    }

    @Test
    void aRunThatFindsNoTestKeepsThePhaseItFinds() throws IOException {
        assertThat(TddLog.record(this.root, Map.of(), "no-tests", NOW)).isEqualTo("START");
        write("{\"entries\": [{\"phase\": \"GREEN\"}, 1]}");
        assertThat(TddLog.record(this.root, Map.of(), "no-tests", NOW)).isEqualTo("START");
        write("{\"entries\": [{\"phase\": \"GREEN\"}]}");
        assertThat(TddLog.record(this.root, Map.of(), "no-tests", NOW)).isEqualTo("GREEN");
        assertThat(state().get("entries")).asInstanceOf(InstanceOfAssertFactories.LIST).hasSize(2);
        assertThat(state()).doesNotContainKey("sessions");
    }

    @Test
    void aLogInAnotherShapeIsRepairedIntoSessionsOrRefused() throws IOException {
        write("{\"entries\": [], \"sessions\": \"bad\", \"currentSession\": \"gone\", \"score\": 1.5, \"flag\": true, "
                + "\"none\": null}");
        TddLog.record(this.root, PASSING, TddLog.PASSED, NOW);
        Map<String, Object> repaired = state();
        assertThat(repaired).containsEntry("score", "1.5").containsEntry("flag", true).containsEntry("none", null);
        assertThat(repaired.get("currentSession")).isNotEqualTo("gone");
        write("{\"currentSession\": \"s1\", \"sessions\": {\"s1\": \"bad\"}}");
        TddLog.record(this.root, PASSING, TddLog.PASSED, NOW);
        assertThat(state().get("sessions").toString()).contains("s1={startedAt=");
        write("{\"currentSession\": \"s1\", \"sessions\": {\"s1\": {\"startedAt\": \"then\", \"entries\": \"bad\"}}}");
        TddLog.record(this.root, PASSING, TddLog.PASSED, NOW);
        assertThat(state().get("sessions").toString()).contains("startedAt=then");
        write("[]");
        assertThatThrownBy(() -> TddLog.record(this.root, PASSING, TddLog.PASSED, NOW)).isInstanceOf(SpecException.class)
            .hasMessage(".spec/state.json is not a JSON object; move it aside to log test runs.");
    }
}
