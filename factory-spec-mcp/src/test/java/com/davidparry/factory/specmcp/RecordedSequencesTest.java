package com.davidparry.factory.specmcp;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Replays the call sequences recorded from the Rust spec tool this server replaces, release 0.7.21, over MCP,
 * and holds every reply and every file the server leaves behind to the recording, byte for byte. The
 * recordings were taken once and are never refreshed by running anything else: they are the contract.
 * {@code recorded/factory-sequence.json} is the factory's own order on an empty catalog: includes, an ask and
 * the requirements under it, validation, a person's decision and the deletes that take an attempt back.
 * {@code recorded/existing-sequence.json} calls every tool, refusals included, on a catalog that already holds
 * requirements and a feature file. Each holds the files a project starts with, then the steps: a tool call
 * with its arguments, or an include of a spec file, each with the reply and every file under the project root
 * afterwards. The includes were recorded through the tool's command line, whose advice names its commands,
 * so an include's reply is compared without its next step.
 */
@Timeout(60)
class RecordedSequencesTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @TempDir
    Path dir;

    @ParameterizedTest
    @ValueSource(strings = { "factory-sequence", "existing-sequence" })
    void everyReplyAndFileMatchesTheRecording(String name) throws IOException {
        Map<String, Object> sequence = recording(name);
        Path root = this.dir.toRealPath();
        for (Map.Entry<String, Object> file : files(sequence.get("setup")).entrySet()) {
            Path path = root.resolve(file.getKey());
            Files.createDirectories(path.getParent());
            Files.writeString(path, (String) file.getValue());
        }
        try (PipedSpecServer server = new PipedSpecServer(root)) {
            List<Map<String, Object>> steps = list(sequence.get("steps"));
            for (int index = 0; index < steps.size(); index++) {
                Map<String, Object> step = steps.get(index);
                Map<String, Object> recorded = map(step.get("reply"));
                String label = name + " step " + index;
                if (step.containsKey("tool")) {
                    PipedSpecServer.Reply reply = server.call((String) step.get("tool"), map(step.get("arguments")));
                    assertEquals(recorded.get("text"), reply.text(), label);
                    assertEquals(recorded.get("isError"), reply.isError(), label);
                }
                else {
                    PipedSpecServer.Reply reply = server.call("include_add", Map.of("path", step.get("include")));
                    assertEquals(withoutNextStep((String) recorded.get("text")), withoutNextStep(reply.text()), label);
                    assertEquals(recorded.get("isError"), reply.isError(), label);
                }
                assertEquals(new TreeMap<>(files(step.get("files"))), snapshot(root), label + " files");
            }
        }
    }

    private static Map<String, Object> withoutNextStep(String reply) {
        Map<String, Object> body = new LinkedHashMap<>(JSON.readValue(reply, new TypeReference<Map<String, Object>>() {
        }));
        body.remove("nextStep");
        return body;
    }

    private static Map<String, Object> snapshot(Path root) throws IOException {
        Map<String, Object> files = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path path : walk.filter(Files::isRegularFile).toList()) {
                String relative = root.relativize(path).toString().replace('\\', '/');
                if (!relative.startsWith(".") && !relative.contains("/.")) {
                    files.put(relative, Files.readString(path, StandardCharsets.UTF_8));
                }
            }
        }
        return files;
    }

    private static Map<String, Object> recording(String name) {
        try (InputStream in = RecordedSequencesTest.class.getResourceAsStream("/recorded/" + name + ".json")) {
            return JSON.readValue(in, new TypeReference<Map<String, Object>>() {
            });
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> files(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> list(Object value) {
        return (List<Map<String, Object>>) value;
    }
}
