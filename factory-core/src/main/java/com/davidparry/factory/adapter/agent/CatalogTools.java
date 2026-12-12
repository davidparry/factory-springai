package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Function;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import com.davidparry.factory.domain.readiness.SpecDocument;

/**
 * The catalog tools for one checkout. They write {@code requirements/requirements.json} in that
 * checkout and answer the deterministic checks. The model breaks the person's request into one
 * business requirement per behavior, using the architecture overview and the existing design to
 * keep a behavior that belongs on this project. These tools number them, link them to the ask,
 * and say what is still wrong.
 */
public final class CatalogTools {

    private final Path catalog;

    private final String project;

    public CatalogTools(Path checkout) {
        this.catalog = checkout.resolve("requirements").resolve("requirements.json");
        this.project = checkout.getFileName().toString();
    }

    @Tool(name = "requirement_ask", description = "Record the person's request as an ask. Leave the architecture overview and the design out of it. Call this once before creating requirements.")
    public String requirementAsk(
            @ToolParam(description = "The person's request, without the architecture overview or the design") String request) {
        return apply(document -> document.ask(request));
    }

    @Tool(name = "requirement_create", description = "Add one business requirement under the latest ask. One behavior, one requirement, small enough to implement and review on its own. Its edge case stays with it.")
    public String requirementCreate(@ToolParam(description = "One business behavior, with no conjunction") String title,
            @ToolParam(description = "As a role, I want the capability, so that the benefit") String story,
            @ToolParam(description = "One Given/When/Then criterion per line, including one edge case") String acceptanceCriteria) {
        return apply(document -> document.create(title, story, acceptanceCriteria));
    }

    @Tool(name = "requirement_reword", description = "Replace the title, story, or criteria of one requirement. A blank field keeps the current wording.")
    public String requirementReword(@ToolParam(description = "The requirement id, such as REQ-001") String id,
            @ToolParam(description = "The replacement title, or empty to keep it") String title,
            @ToolParam(description = "The replacement story, or empty to keep it") String story,
            @ToolParam(description = "The replacement criteria, one per line, or empty to keep them") String acceptanceCriteria) {
        return apply(document -> document.reword(id, title, story, acceptanceCriteria));
    }

    @Tool(name = "validate_spec", description = "Check the catalog structure. valid means it can be kept. Anything else is the list of issues.")
    public String validateSpec() {
        return apply(SpecDocument::validate);
    }

    @Tool(name = "refine_requirement", description = "Check one requirement's wording. clean means nothing to reword. Anything else is the list of findings.")
    public String refineRequirement(@ToolParam(description = "The requirement id") String id) {
        return apply(document -> document.refine(id));
    }

    @Tool(name = "requirement_decide", description = "Mark the ask complete once validate_spec is valid and every derived requirement refines clean.")
    public String requirementDecide() {
        return apply(SpecDocument::decide);
    }

    @Tool(name = "list_requirements", description = "List the requirements in the catalog: id, kind, status, and title.")
    public String listRequirements() {
        return apply(SpecDocument::list);
    }

    private String apply(Function<SpecDocument, String> action) {
        SpecDocument document;
        try {
            document = SpecDocument.load(this.catalog, this.project);
        }
        catch (IOException ex) {
            return "The catalog could not be read: " + this.catalog;
        }
        String reply = action.apply(document);
        if (!document.changed()) {
            return reply;
        }
        try {
            document.store(this.catalog);
        }
        catch (IOException ex) {
            return "The catalog could not be written: " + this.catalog;
        }
        return reply;
    }
}
