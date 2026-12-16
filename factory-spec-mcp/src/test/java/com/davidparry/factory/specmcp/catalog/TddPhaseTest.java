package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TddPhaseTest {

    @TempDir
    Path dir;

    Path root;

    @BeforeEach
    void root() throws IOException {
        this.root = this.dir.toRealPath();
        Files.createDirectories(this.root.resolve(".spec"));
    }

    private void write(String path, String content) throws IOException {
        Files.writeString(this.root.resolve(path), content);
    }

    @Test
    void aProjectNoTestRunWasRecordedForIsAtStart() throws IOException {
        assertThat(TddPhase.of(this.root)).isEqualTo(TddPhase.START);
        Files.createDirectories(this.root.resolve(".spec/state.json"));
        assertThat(TddPhase.of(this.root)).isEqualTo(TddPhase.START);
    }

    @Test
    void theNewestEntryOfTheCurrentSessionGivesThePhase() throws IOException {
        write(".spec/state.json", """
                {"instructions": "", "currentSession": "s2", "sessions": {
                  "s1": {"entries": [{"phase": "GREEN"}]},
                  "s2": {"entries": [{"phase": "RED"}, {"phase": "GREEN"}, {"phase": "REFACTOR"}]}}}
                """);
        assertThat(TddPhase.of(this.root)).isEqualTo("REFACTOR");
    }

    @Test
    void theMemoryFileNamesTheSessionWhenTheStateFileDoesNot() throws IOException {
        write(".spec/state.json", """
                {"instructions": "", "sessions": {"s1": {"entries": [{"phase": "GREEN"}]}}}
                """);
        assertThat(TddPhase.of(this.root)).isEqualTo(TddPhase.START);
        write(".spec/memory.json", "{\"sessions\": {}}");
        assertThat(TddPhase.of(this.root)).isEqualTo(TddPhase.START);
        write(".spec/memory.json", "{\"currentSession\": \"s1\", \"sessions\": {}}");
        assertThat(TddPhase.of(this.root)).isEqualTo("GREEN");
    }

    @Test
    void aFileFromBeforeSessionsKeepsASingleLog() throws IOException {
        write(".spec/state.json", "{\"instructions\": \"\", \"entries\": [{\"phase\": \"RED\"}, {\"phase\": \"GREEN\"}]}");
        assertThat(TddPhase.of(this.root)).isEqualTo("GREEN");
        write(".spec/state.json", "{\"instructions\": \"\"}");
        assertThat(TddPhase.of(this.root)).isEqualTo(TddPhase.START);
    }

    @Test
    void aSessionWithNothingLoggedOrNoPhaseNamedIsAtStart() throws IOException {
        for (String sessions : new String[] { "{}", "{\"s1\": {\"entries\": []}}", "{\"s1\": {\"entries\": \"GREEN\"}}",
                "{\"s1\": {\"entries\": [{\"phase\": 3}]}}" }) {
            write(".spec/state.json", "{\"currentSession\": \"s1\", \"sessions\": " + sessions + "}");
            assertThat(TddPhase.of(this.root)).as(sessions).isEqualTo(TddPhase.START);
        }
    }

    @Test
    void aStateOrMemoryFileThatIsNotJsonIsRefused() throws IOException {
        write(".spec/state.json", "{");
        assertThatThrownBy(() -> TddPhase.of(this.root)).isInstanceOf(SpecException.class)
            .hasMessageStartingWith(".spec/state.json is not valid JSON - ");
        write(".spec/state.json", "{\"sessions\": {}}");
        write(".spec/memory.json", "[");
        assertThatThrownBy(() -> TddPhase.of(this.root)).isInstanceOf(SpecException.class)
            .hasMessageStartingWith(".spec/memory.json is not valid JSON - ");
    }

    @Test
    void aStateFileThatCannotBeReadIsRefusedWithWhy() throws IOException {
        write(".spec/state.json", "{}");
        Path state = this.root.resolve(".spec/state.json");
        Files.setPosixFilePermissions(state, Set.of());
        try {
            assertThatThrownBy(() -> TddPhase.of(this.root)).isInstanceOf(SpecException.class)
                .hasMessage(".spec/state.json is not readable - Permission denied (os error 13)");
        }
        finally {
            Files.setPosixFilePermissions(state, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        }
    }
}
