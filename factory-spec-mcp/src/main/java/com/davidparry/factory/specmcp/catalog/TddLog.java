package com.davidparry.factory.specmcp.catalog;

import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import tools.jackson.databind.JsonNode;

/**
 * The test-driven phase log in {@code .spec/state.json}, read for {@code get_tdd_state} and appended to by
 * {@code run_tests}, in the format the spec tool writes: sessions by id, the current session named, and
 * per session its entries, each the time of one run, the phase it left and its counts. A passing run
 * leaves GREEN, a failing or broken one RED, and a run that found no test keeps the phase it found.
 */
public final class TddLog {

    /** The instructions a log this server starts carries for whoever opens the file. */
    static final String INSTRUCTIONS = "This file is the test-driven phase log of this project. Each entry records "
            + "one test run: when it ran, the phase it left - RED when a test failed or the build broke, GREEN when "
            + "every test passed - and its counts. The newest entry of the current session is the current phase. "
            + "Test runs append to it; do not edit it by hand.";

    /** A run in which every test passed. */
    public static final String PASSED = "passed";

    /** A run in which a test failed. */
    public static final String FAILED = "failed";

    /** A run whose build broke before or while the tests ran. */
    public static final String BROKEN = "broken";

    private static final List<String> COUNTS = List.of("tests", "failures", "errors", "skipped");

    private TddLog() {
    }

    /** The phase, the newest run's counts, the latest entries and what to do next, for the project at {@code root}. */
    public static Map<String, Object> report(Path root) {
        List<?> entries = TddPhase.entries(root).map(node -> (List<?>) plain(node)).orElse(List.of());
        Map<?, ?> newest = entries.isEmpty() ? Map.of() : map(entries.getLast());
        String phase = TddPhase.of(root);
        List<Map<String, Object>> latest = entries.subList(Math.max(0, entries.size() - 3), entries.size()).stream()
            .map(TddLog::map).map(entry -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("timestamp", entry.get("timestamp"));
                row.put("phase", entry.get("phase"));
                row.put("lastRun", counts(map(entry.get("lastRun"))));
                return row;
            }).toList();
        Object instructions = TddPhase.state(root).map(state -> state.path("instructions")).filter(JsonNode::isString)
            .map(JsonNode::stringValue).orElse(INSTRUCTIONS);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("phase", phase);
        body.put("lastRun", counts(map(newest.get("lastRun"))));
        body.put("nextStep", nextStep(phase));
        body.put("refactorLog", newest.get("refactorLog") instanceof List<?> log ? log : List.of());
        body.put("entries", latest);
        body.put("instructions", instructions);
        return body;
    }

    /**
     * Append the run {@code outcome}, one of {@link #PASSED}, {@link #FAILED}, {@link #BROKEN} or anything
     * else for a run that found no test, with its counts {@code run} (tests, failures, errors, skipped and
     * failureDetails), to the current session's log of the project at {@code root}; the phase it leaves.
     */
    @SuppressWarnings("unchecked")
    public static String record(Path root, Map<String, Object> run, String outcome, Instant now) {
        Object read = TddPhase.state(root).map(TddLog::plain).orElseGet(LinkedHashMap::new);
        if (!(read instanceof Map<?, ?>)) {
            throw new SpecException(TddPhase.STATE_FILE + " is not a JSON object; move it aside to log test runs.");
        }
        Map<String, Object> state = (Map<String, Object>) read;
        String timestamp = DateTimeFormatter.ISO_INSTANT.format(now.truncatedTo(ChronoUnit.SECONDS));
        state.putIfAbsent("instructions", INSTRUCTIONS);
        List<Object> entries;
        if (state.get("entries") instanceof List<?> legacy && !state.containsKey("sessions")) {
            entries = (List<Object>) legacy;
        }
        else {
            Map<String, Object> sessions = state.get("sessions") instanceof Map<?, ?> found
                    ? (Map<String, Object>) found : new LinkedHashMap<>();
            String current = TddPhase.state(root).flatMap(file -> TddPhase.session(root, file))
                .filter(sessions::containsKey).orElseGet(() -> UUID.randomUUID().toString());
            Map<String, Object> session = sessions.get(current) instanceof Map<?, ?> found
                    ? (Map<String, Object>) found : new LinkedHashMap<>(Map.of("startedAt", timestamp));
            session.put("lastActiveAt", timestamp);
            if (!(session.get("entries") instanceof List<?>)) {
                session.put("entries", new ArrayList<>());
            }
            entries = (List<Object>) session.get("entries");
            sessions.put(current, session);
            state.put("currentSession", current);
            state.put("sessions", sessions);
        }
        String previous = entries.isEmpty() ? TddPhase.START
                : Objects.toString(map(entries.getLast()).get("phase"), TddPhase.START);
        String phase = switch (outcome) {
            case PASSED -> "GREEN";
            case FAILED, BROKEN -> "RED";
            default -> previous;
        };
        Map<String, Object> lastRun = counts(run);
        lastRun.put("failureDetails", run.get("failureDetails") instanceof List<?> details ? details : List.of());
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("timestamp", timestamp);
        entry.put("phase", phase);
        entry.put("lastRun", lastRun);
        entry.put("refactorLog", List.of());
        entry.put("attemptLog", List.of());
        entries.add(entry);
        new ProjectFiles(root).write(TddPhase.STATE_FILE, JsonText.pretty(state) + "\n");
        return phase;
    }

    private static String nextStep(String phase) {
        return switch (phase) {
            case TddPhase.START -> "No test run is recorded yet; the next run records the first phase.";
            case "RED" -> "The last run failed: the bar stays RED until the production code makes every test pass.";
            case "GREEN" -> "The last run passed: every test is GREEN.";
            default -> "The log is at " + phase + "; the next test run records a new phase.";
        };
    }

    private static Map<String, Object> counts(Map<?, ?> run) {
        Map<String, Object> counts = new LinkedHashMap<>();
        COUNTS.forEach(name -> counts.put(name, run.get(name) instanceof Long number ? number
                : run.get(name) instanceof Integer number ? number.longValue() : 0L));
        return counts;
    }

    private static Map<?, ?> map(Object value) {
        return value instanceof Map<?, ?> map ? map : Map.of();
    }

    /** {@code node} as plain values JSON text writes back: maps and lists that can grow, strings, whole numbers, flags. */
    static Object plain(JsonNode node) {
        if (node.isObject()) {
            Map<String, Object> members = new LinkedHashMap<>();
            node.propertyStream().forEach(member -> members.put(member.getKey(), plain(member.getValue())));
            return members;
        }
        if (node.isArray()) {
            return node.valueStream().map(TddLog::plain).collect(Collectors.toCollection(ArrayList::new));
        }
        if (node.isIntegralNumber()) {
            return node.longValue();
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        if (node.isNull()) {
            return null;
        }
        return node.asString();
    }
}
