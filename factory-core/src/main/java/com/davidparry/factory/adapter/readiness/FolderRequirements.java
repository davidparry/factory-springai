package com.davidparry.factory.adapter.readiness;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.readiness.RequirementsCatalog;
import com.davidparry.factory.domain.readiness.RequirementsCatalog.Requirement;
import com.davidparry.factory.domain.readiness.RequirementsOutcome;
import com.davidparry.factory.domain.readiness.RequirementsProposer;

/**
 * Writes the accepted requirements into {@code requirements.json} under
 * {@code factory.requirements.directory}, {@code target/requirements} by default, and into long-term
 * memory. The file is the application's catalog: each acceptance adds its entries, and a later
 * acceptance of the same id replaces that entry. The merged file is one pinned proposition on the
 * application context. Each run context also keeps that work's own entries. {@code target/} is not
 * tracked, so a run does not put the catalog in the working tree.
 */
public final class FolderRequirements implements RequirementsOutcome {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path file;

    private final String project;

    private final AdmissionGates gates;

    private final ContextLocks locks;

    private final Clock clock;

    public FolderRequirements(Path directory, String project, AdmissionGates gates, ContextLocks locks, Clock clock) {
        this.file = Objects.requireNonNull(directory, "directory").resolve("requirements.json");
        if (project == null || project.isBlank()) {
            throw new IllegalArgumentException("A requirements catalog needs a project");
        }
        this.project = project.strip();
        this.gates = Objects.requireNonNull(gates, "gates");
        this.locks = Objects.requireNonNull(locks, "locks");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void accepted(BoardView board, List<ContextId> contexts) {
        RequirementsCatalog.Accepted accepted = RequirementsCatalog.accepted(board, this.project).orElse(null);
        if (accepted == null) {
            return;
        }
        RequirementsCatalog merged = store(accepted.catalog());
        Instant now = this.clock.instant();
        admit(RequirementsProposer.APPLICATION,
                RequirementsProposer.application(board.work(), merged, accepted.sequence(), now));
        for (ContextId context : contexts) {
            if (!RequirementsProposer.APPLICATION.equals(context)) {
                admit(context, RequirementsProposer.work(board.work(), context, accepted, now));
            }
        }
    }

    /** Reads the file, merges {@code incoming}, and writes the catalog back. */
    public RequirementsCatalog store(RequirementsCatalog incoming) {
        RequirementsCatalog merged = read().merge(incoming);
        try {
            Files.createDirectories(this.file.getParent());
            Files.writeString(this.file, merged.toJson());
        }
        catch (IOException exception) {
            throw new IllegalStateException("Could not write " + this.file, exception);
        }
        return merged;
    }

    private RequirementsCatalog read() {
        if (!Files.isRegularFile(this.file)) {
            return RequirementsCatalog.empty();
        }
        try {
            return catalog(JSON.readTree(Files.readString(this.file)));
        }
        catch (IOException exception) {
            throw new IllegalStateException("Could not read " + this.file, exception);
        }
    }

    private static RequirementsCatalog catalog(JsonNode root) {
        List<Requirement> requirements = new ArrayList<>();
        for (JsonNode node : root.path("requirements")) {
            List<String> criteria = new ArrayList<>();
            node.path("acceptanceCriteria").forEach(item -> criteria.add(item.asString()));
            requirements.add(new Requirement(node.path("id").asString(), node.path("title").asString(),
                    node.path("status").asString("pending"), node.path("story").asString(), criteria,
                    node.path("featureFile").asString(RequirementsCatalog.FEATURE_FILE)));
        }
        return new RequirementsCatalog(root.path("project").asString(""), root.path("description").asString(""),
                requirements);
    }

    private void admit(ContextId context, Proposition proposition) {
        this.locks.withLock(context, () -> this.gates.admit(proposition, proposition.created()));
    }
}
