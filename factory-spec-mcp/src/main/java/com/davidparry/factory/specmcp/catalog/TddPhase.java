package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The test-driven phase the test runs left recorded for a project in {@code .spec/state.json}: the phase
 * of the newest entry in the current session's log, or in the single log a file from before sessions
 * holds. The current session is the one the state file names, else the one the memory file beside it
 * names. A project without the file, or with nothing logged for its current session, is at START. The
 * spec tool's runs and this server's {@code run_tests} both write the log, in the same format.
 */
public final class TddPhase {

    /** The phase of a project nothing has recorded a test run for. */
    public static final String START = "START";

    static final String STATE_FILE = ".spec/state.json";

    private static final String MEMORY_FILE = ".spec/memory.json";

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private TddPhase() {
    }

    /** The phase recorded for the project at {@code root}, a real path. */
    public static String of(Path root) {
        return entries(root).map(entries -> entries.get(entries.size() - 1).path("phase")).filter(JsonNode::isString)
            .map(JsonNode::stringValue).orElse(START);
    }

    /** The current session's log, oldest entry first; empty when nothing is logged. */
    static Optional<JsonNode> entries(Path root) {
        JsonNode state = state(root).orElse(null);
        if (state == null) {
            return Optional.empty();
        }
        JsonNode entries = state.path("entries");
        if (state.has("sessions")) {
            String current = session(root, state).orElse(null);
            entries = current == null ? null : state.path("sessions").path(current).path("entries");
        }
        if (entries == null || !entries.isArray() || entries.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(entries);
    }

    /** The state file as it is on disk. */
    static Optional<JsonNode> state(Path root) {
        return read(root, STATE_FILE);
    }

    /** The current session of {@code state}: the one it names, else the one the memory file names. */
    static Optional<String> session(Path root, JsonNode state) {
        return current(state).or(() -> read(root, MEMORY_FILE).flatMap(TddPhase::current));
    }

    private static Optional<String> current(JsonNode file) {
        JsonNode id = file.path("currentSession");
        return id.isString() ? Optional.of(id.stringValue()) : Optional.empty();
    }

    private static Optional<JsonNode> read(Path root, String path) {
        Optional<Path> file = ProjectPaths.confine(root, path).filter(Files::isRegularFile);
        if (file.isEmpty()) {
            return Optional.empty();
        }
        String text;
        try {
            text = Files.readString(file.get());
        }
        catch (IOException ex) {
            throw new SpecException(path + " is not readable - " + ProjectPaths.reason(ex));
        }
        try {
            return Optional.of(MAPPER.readTree(text));
        }
        catch (JacksonException ex) {
            throw new SpecException(path + " is not valid JSON - " + ex.getOriginalMessage());
        }
    }
}
