package com.davidparry.factory.specmcp.conformance;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.davidparry.factory.specmcp.PipedSpecServer;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.SpecJson;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * One scenario's project and the server answering for it. As in the harness, the Givens that describe a
 * spec build it in memory, and it is written to {@code requirements/requirements.json} with the feature
 * file its requirements name just before the first tool call; a Given that writes a file writes it at
 * once. Every call goes over MCP, and the replies are kept for the Thens.
 */
public final class ConformanceWorld {

    static final String SPEC_PATH = "requirements/requirements.json";

    static final String FEATURE_FILE = "features/x.feature";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private Path root;

    private PipedSpecServer server;

    private Spec unwritten;

    private boolean featureFileExists;

    private final Set<String> tagged = new LinkedHashSet<>();

    /** The last reply that was a report. */
    Map<String, Object> report;

    /** The feature list the last {@code feature_list} gave. */
    List<Map<String, Object>> featureList;

    /** The last refusal, cleared by a call that could have been refused and was not. */
    String error;

    /** The root spec file as a step remembered it. */
    String remembered;

    /** The root spec file as the last Given that edited it left it. */
    String specAtStart;

    /** The requirement the harness gives every spec Given: valid, pending, and naming its feature file. */
    static Requirement requirement(String id) {
        Requirement requirement = new Requirement();
        requirement.id = id;
        requirement.title = "A title";
        requirement.status = "pending";
        requirement.story = "As a user, I want things so that value.";
        requirement.acceptanceCriteria = new ArrayList<>(List.of("Given a, when b, then 3"));
        requirement.featureFile = FEATURE_FILE;
        return requirement;
    }

    Path root() {
        if (this.root == null) {
            try {
                this.root = Files.createTempDirectory("spec-conformance").toRealPath();
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
        return this.root;
    }

    /** Add {@code requirement} to the spec being described, its feature file on disk when {@code onDisk}. */
    void describe(Requirement requirement, boolean onDisk) {
        if (this.unwritten == null) {
            this.unwritten = new Spec();
        }
        this.unwritten.requirements.add(requirement);
        this.featureFileExists |= onDisk;
    }

    /** The requirement described last. */
    Requirement described() {
        return this.unwritten.requirements.getLast();
    }

    /** A scenario tagged {@code @id} in the feature file. */
    void tag(String id) {
        this.tagged.add(id);
    }

    void write(String path, String content) {
        try {
            Path file = root().resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** The file at {@code path}, or null when there is none. */
    String read(String path) {
        Path file = root().resolve(path);
        try {
            return Files.exists(file) ? Files.readString(file) : null;
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** Change the spec file at {@code path}, starting from an empty one when there is none. */
    void edit(String path, Consumer<Spec> change) {
        String content = read(path);
        Spec spec = content == null ? new Spec() : SpecJson.read(content, path);
        change.accept(spec);
        write(path, SpecJson.render(spec));
        if (path.equals(SPEC_PATH)) {
            this.specAtStart = read(SPEC_PATH);
        }
    }

    /** The spec file at {@code path} as it is on disk. */
    Spec written(String path) {
        String content = read(path);
        assertThat(content).as(path + " was written").isNotNull();
        return SpecJson.read(content, path);
    }

    /** The requirement {@code id} as the root spec file holds it. */
    Requirement writtenRequirement(String id) {
        return written(SPEC_PATH).requirements.stream().filter(r -> r.id.equals(id)).findFirst()
            .orElseThrow(() -> new AssertionError(id + " is not in " + read(SPEC_PATH)));
    }

    /** Call {@code tool}, writing the described spec first when it is not on disk yet. */
    PipedSpecServer.Reply call(String tool, Map<String, Object> arguments) {
        if (this.unwritten != null) {
            if (this.unwritten.project.isBlank()) {
                this.unwritten.project = "Test Project";
            }
            write(SPEC_PATH, SpecJson.render(this.unwritten));
            this.unwritten = null;
            if (this.featureFileExists) {
                StringBuilder feature = new StringBuilder("Feature: X\n");
                this.tagged.forEach(id -> feature.append("\n  @").append(id).append("\n  Scenario: ").append(id)
                    .append("\n    Given a step\n"));
                write(FEATURE_FILE, feature.toString());
            }
        }
        if (this.server == null) {
            try {
                this.server = new PipedSpecServer(root());
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
        return this.server.call(tool, arguments);
    }

    /** The report {@code tool} gives, which must not be a refusal. */
    Map<String, Object> ok(String tool, Map<String, Object> arguments) {
        PipedSpecServer.Reply reply = call(tool, arguments);
        assertThat(reply.isError()).as(reply.text()).isFalse();
        this.report = JSON.readValue(reply.text(), new TypeReference<Map<String, Object>>() {
        });
        return this.report;
    }

    /** The refusal {@code tool} gives, which it must give. */
    String refused(String tool, Map<String, Object> arguments) {
        PipedSpecServer.Reply reply = call(tool, arguments);
        assertThat(reply.isError()).as(reply.text()).isTrue();
        this.error = reply.text();
        return this.error;
    }

    /** Call {@code tool}, keeping its report or its refusal for the Thens to judge. */
    void attempt(String tool, Map<String, Object> arguments) {
        PipedSpecServer.Reply reply = call(tool, arguments);
        if (reply.isError()) {
            this.error = reply.text();
        }
        else {
            this.error = null;
            this.report = JSON.readValue(reply.text(), new TypeReference<Map<String, Object>>() {
            });
        }
    }

    /** The feature list, which must not be refused. */
    List<Map<String, Object>> features() {
        PipedSpecServer.Reply reply = call("feature_list", Map.of());
        assertThat(reply.isError()).as(reply.text()).isFalse();
        this.featureList = JSON.readValue(reply.text(), new TypeReference<List<Map<String, Object>>>() {
        });
        return this.featureList;
    }

    /** What {@code requirement_decide} reports on {@code ask} with nothing decided, which writes nothing. */
    Map<String, Object> askReport(String ask) {
        PipedSpecServer.Reply reply = call("requirement_decide", Map.of("id", ask));
        assertThat(reply.isError()).as(reply.text()).isFalse();
        return JSON.readValue(reply.text(), new TypeReference<Map<String, Object>>() {
        });
    }

    /** What {@code get_requirement} shows for {@code id}. */
    Map<String, Object> shown(String id) {
        PipedSpecServer.Reply reply = call("get_requirement", Map.of("id", id));
        assertThat(reply.isError()).as(reply.text()).isFalse();
        return JSON.readValue(reply.text(), new TypeReference<Map<String, Object>>() {
        });
    }

    /** Stop the server and remove the project. */
    void close() throws IOException {
        if (this.server != null) {
            this.server.close();
        }
        if (this.root != null) {
            try (Stream<Path> paths = Files.walk(this.root)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }
}
