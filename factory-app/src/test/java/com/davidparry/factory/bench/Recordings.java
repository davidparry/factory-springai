package com.davidparry.factory.bench;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.domain.agent.ToolId;

/**
 * Live replies kept for the offline gate. With {@code -Dbench.record=true} a live suite writes each
 * case run that passed every check to {@code agent-bench/<agent-id>/recordings/<case>.yml}: the
 * model turns, and a hash of the pack, the tools and the case the agent was given. Offline, a
 * recording stands in for the case's script, and its hash must still match: a changed pack or case
 * makes it stale, and the gate fails until it is recorded again or deleted.
 */
public final class Recordings {

    /** Where a recording is written: the bench's sources, from the module the suite runs in. */
    public static final Path SOURCES = Path.of("src", "test", "resources", AgentBenchRegistry.ROOT);

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private Recordings() {
    }

    /** A recorded case: the suite and model it came from, the hash it was made for, and its turns. */
    public record Recording(String location, String suite, String model, String hash, List<Map<String, Object>> turns) {
    }

    /** The hash of what {@code entry}'s agent is given on {@code run}: its pack, its tools and the case's seeds. */
    public static String hash(BenchEntry entry, AgentCase run) {
        StringBuilder text = new StringBuilder(entry.pack().composedSystemPrompt()).append('\n');
        text.append(new TreeSet<>(entry.pack().tools().stream().map(ToolId::value).toList())).append('\n');
        text.append(run.input()).append('\n').append(run.board()).append('\n').append(run.longTerm()).append('\n')
                .append(run.mcp());
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Writes {@code ran}'s model turns as {@code run}'s recording under {@code sources}. */
    public static Path write(Path sources, BenchEntry entry, AgentCase run, CaseRun ran, BenchManifest.Suite suite) {
        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("case", run.id());
        recording.put("suite", suite.code());
        recording.put("model", entry.model().toString());
        recording.put("hash", hash(entry, run));
        recording.put("turns", turns(entry, ran));
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setWidth(120);
        String header = "# Recorded by the " + suite.code() + " suite from " + entry.model() + " on " + LocalDate.now()
                + " with -Dbench.record=true.\n# The offline gate replays these turns in place of the case's script, "
                + "and fails once the hash no longer matches.\n";
        Path path = sources.resolve(entry.id().value()).resolve("recordings").resolve(run.id() + ".yml");
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, header + new Yaml(options).dump(recording), StandardCharsets.UTF_8);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return path;
    }

    /** {@code run}'s recording on the classpath, under {@code root}, if it has one. */
    public static Optional<Recording> find(String root, BenchEntry entry, AgentCase run) {
        String location = root + "/" + entry.id().value() + "/recordings/" + run.id() + ".yml";
        try (InputStream in = Recordings.class.getClassLoader().getResourceAsStream(location)) {
            if (in == null) {
                return Optional.empty();
            }
            Map<String, Object> read = new Yaml().load(in);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> turns = (List<Map<String, Object>>) read.getOrDefault("turns", List.of());
            return Optional.of(new Recording(location, String.valueOf(read.get("suite")), String.valueOf(read.get("model")),
                    String.valueOf(read.get("hash")), turns));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** The recording's turns as a case script: a list of turns for a workflow agent, replies by agent otherwise. */
    public static AgentCase replaying(BenchEntry entry, AgentCase run, Recording recording) {
        if (entry.runner() == BenchEntry.Runner.IMPROVEMENT) {
            ObjectNode script = JsonNodeFactory.instance.objectNode();
            for (Map<String, Object> turn : recording.turns()) {
                ArrayNode replies = script.has(String.valueOf(turn.get("agent")))
                        ? (ArrayNode) script.get(String.valueOf(turn.get("agent")))
                        : script.putArray(String.valueOf(turn.get("agent")));
                replies.add(String.valueOf(turn.get("reply")));
            }
            return withScript(run, script);
        }
        ArrayNode script = JsonNodeFactory.instance.arrayNode();
        for (Map<String, Object> turn : recording.turns()) {
            ObjectNode next = script.addObject();
            if (!entry.id().value().equals(turn.get("agent"))) {
                next.put("agent", String.valueOf(turn.get("agent")));
            }
            if (turn.containsKey("tool")) {
                next.put("tool", String.valueOf(turn.get("tool")));
                next.set("arguments", JSON.readTree(String.valueOf(turn.getOrDefault("arguments", "{}"))));
            }
            else {
                next.put("reply", String.valueOf(turn.get("reply")));
            }
        }
        return withScript(run, script);
    }

    private static AgentCase withScript(AgentCase run, tools.jackson.databind.JsonNode script) {
        return new AgentCase(run.id(), run.label(), run.targets(), run.live(), run.input(), run.board(), run.longTerm(),
                run.mcp(), run.expect(), script, run.source(), run.variant());
    }

    /** Each model call's reply as a turn: a tool call per tool-call line, otherwise the reply's text. */
    static List<Map<String, Object>> turns(BenchEntry entry, CaseRun ran) {
        List<Map<String, Object>> turns = new ArrayList<>();
        for (CaseRun.ModelCall call : ran.calls()) {
            List<String> text = new ArrayList<>();
            boolean tools = false;
            for (String line : call.reply().split("\n", -1)) {
                if (line.startsWith("tool-call ")) {
                    String rest = line.substring("tool-call ".length());
                    int space = rest.indexOf(' ');
                    Map<String, Object> turn = new LinkedHashMap<>();
                    turn.put("agent", call.agent());
                    turn.put("tool", space < 0 ? rest : rest.substring(0, space));
                    turn.put("arguments", space < 0 ? "{}" : rest.substring(space + 1));
                    turns.add(turn);
                    tools = true;
                }
                else if (!line.startsWith("finish: ")) {
                    text.add(line);
                }
            }
            if (!tools) {
                Map<String, Object> turn = new LinkedHashMap<>();
                turn.put("agent", call.agent());
                turn.put("reply", String.join("\n", text).strip());
                turns.add(turn);
            }
        }
        return turns;
    }
}
