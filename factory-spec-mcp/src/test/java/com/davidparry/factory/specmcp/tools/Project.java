package com.davidparry.factory.specmcp.tools;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Question;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;
import com.davidparry.factory.specmcp.catalog.SpecJson;
import com.davidparry.factory.specmcp.project.RunSettings;
import com.davidparry.factory.specmcp.rules.Asks;
import com.davidparry.factory.specmcp.rules.Fingerprints;

import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A project on disk with its spec tools, for the tools' tests: catalogs written as the earlier tool or a
 * hand edit could have left them, and replies read back as JSON. Every requirement built here is worded to
 * pass validation and the wording review unless a test changes it.
 */
final class Project {

    static final String STORY = "As a shopper, I want to pay by card, so that my order ships.";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    final Path root;

    final SpecTools tools;

    Project(Path dir) {
        this(dir, RunSettings.OFF);
    }

    Project(Path dir, RunSettings settings) {
        try {
            this.root = dir.toRealPath();
            Files.createDirectories(this.root.resolve("requirements"));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        this.tools = new SpecTools(this.root, settings);
    }

    static String criterion(String id) {
        return "Given an empty cart for " + id + ", when I pay, then the payment is refused";
    }

    static Requirement actionable(String id, String title) {
        Requirement requirement = new Requirement();
        requirement.id = id;
        requirement.title = title;
        requirement.status = "pending";
        requirement.story = STORY;
        requirement.acceptanceCriteria = new ArrayList<>(List.of(criterion(id)));
        return requirement;
    }

    static Requirement child(String id, String title, String parent, Acceptance.By by) {
        Requirement child = actionable(id, title);
        child.type = Requirement.ACTIONABLE;
        child.parent = parent;
        if (by != null) {
            Asks.accept(child, by);
        }
        return child;
    }

    static Requirement ask(String id, Decomposition.Mode mode, String... derived) {
        Requirement ask = Asks.newAsk(id, "Shoppers pay for their order by card.", mode);
        ask.derived = new ArrayList<>(List.of(derived));
        return ask;
    }

    static Proposal proposal(long number, Requirement wording, Proposal.Status status, String requirement) {
        Proposal proposal = Asks.proposalFrom(wording, number, status);
        proposal.requirement = requirement;
        return proposal;
    }

    static Proposal bare(long number, String title) {
        Proposal proposal = new Proposal();
        proposal.number = number;
        proposal.title = title;
        proposal.fingerprint = Fingerprints.wording(title, "", List.of());
        return proposal;
    }

    static Question question(long number, String text, boolean blocking) {
        Question question = new Question();
        question.number = number;
        question.text = text;
        question.blocking = blocking;
        return question;
    }

    /** {@code requirements/requirements.json} holding {@code requirements}, its asks settled against them. */
    Project catalog(Requirement... requirements) {
        Spec spec = new Spec();
        spec.project = "shop";
        spec.requirements = new ArrayList<>(List.of(requirements));
        spec.requirements.stream().filter(Requirement::isAsk).forEach(ask -> Asks.settle(ask, spec));
        return write("requirements.json", spec);
    }

    Project write(String catalogPath, Spec spec) {
        return text("requirements/" + catalogPath, SpecJson.render(spec));
    }

    Project text(String path, String content) {
        try {
            Path file = this.root.resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return this;
    }

    String read(String path) {
        try {
            return Files.readString(this.root.resolve(path));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    Requirement requirement(String id) {
        return SpecJson.read(read("requirements/requirements.json"), "requirements.json").requirements.stream()
            .filter(r -> r.id.equals(id)).findFirst().orElseThrow();
    }

    /** The reply to {@code tool}, which must succeed, as JSON. */
    Map<String, Object> ok(String tool, Map<String, Object> arguments) {
        CallToolResult result = this.tools.call(tool, arguments);
        String text = text(result);
        assertThat(result.isError()).as(text).isFalse();
        return JSON.readValue(text, new TypeReference<Map<String, Object>>() {
        });
    }

    /** The refusal {@code tool} gives. */
    String refused(String tool, Map<String, Object> arguments) {
        CallToolResult result = this.tools.call(tool, arguments);
        assertThat(result.isError()).as(text(result)).isTrue();
        return text(result);
    }

    static String text(CallToolResult result) {
        return ((TextContent) result.content().getFirst()).text();
    }
}
