package com.davidparry.factory.adapter.agent;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.adapter.readiness.SpecCalls;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;
import com.davidparry.factory.domain.readiness.SessionRepositories.TechnicalRequirement;
import com.davidparry.factory.domain.readiness.SpecCheckpoint;
import com.davidparry.factory.domain.readiness.SpecDocument;

import io.modelcontextprotocol.client.McpSyncClient;

/** Catalog and technical-design writes in a run's checkouts. */
final class CheckoutCatalog {

    private final CheckoutSessions host;

    CheckoutCatalog(CheckoutSessions host) {
        this.host = host;
    }

    List<String> write(BoardView board, CatalogDraft draft) {
        List<String> written = new ArrayList<>();
        for (Path checkout : this.host.destinations(board, AgentId.REQUIREMENTS_CATALOG)) {
            CheckoutSessions.Attempt attempt = this.host.catalogs.get(checkout);
            if (attempt != null && this.host.writeCatalog(checkout, attempt, draft)) {
                written.add(checkout.getFileName() + " " + attempt.ask());
            }
        }
        return List.copyOf(written);
    }

    void beginDesign(BoardView board) {
        for (Path checkout : this.host.destinations(board, AgentId.DESIGN_TECHNICAL)) {
            if (this.host.spec.client(checkout).isPresent()) {
                this.host.designs.put(checkout, CheckoutSessions.Snapshot.of(this.host.document(checkout)));
            }
        }
    }

    void acceptDesign(BoardView board, String narrative, List<TechnicalRequirement> requirements) {
        Objects.requireNonNull(board, "board");
        List<Path> checkouts = this.host.destinations(board, AgentId.DESIGN_TECHNICAL);
        Map<Path, CheckoutSessions.TechnicalWrite> writes = new LinkedHashMap<>();
        for (Path checkout : checkouts) {
            this.host.spec.client(checkout).ifPresent(server -> {
                SpecDocument current = this.host.document(checkout);
                CheckoutSessions.Snapshot begun = this.host.designs.remove(checkout);
                CheckoutSessions.Snapshot before = begun != null ? begun : CheckoutSessions.Snapshot.of(current);
                List<SpecDocument.Entry> written = current.entries().stream().filter(entry -> !entry.ask()
                        && !before.ids().contains(entry.id()) && CheckoutSessions.TECHNICAL.equals(entry.file())).toList();
                writes.put(checkout, new CheckoutSessions.TechnicalWrite(server, before, current, written));
            });
        }
        try {
            List<String> proposed = requirements.stream().map(TechnicalRequirement::criterion).toList();
            for (CheckoutSessions.TechnicalWrite write : writes.values()) {
                CheckoutSessions.checkTechnicalCriteria(write, proposed);
            }
        }
        catch (StepFailureException ex) {
            // Legacy agents may have written directly before returning their structured proposal.
            writes.forEach((checkout, write) -> {
                try {
                    this.host.undo(write.server(), checkout, write.before(), AgentId.DESIGN_TECHNICAL);
                }
                catch (RuntimeException rollback) {
                    ex.addSuppressed(rollback);
                }
            });
            throw ex;
        }
        for (Path checkout : checkouts) {
            CheckoutSessions.TechnicalWrite write = writes.get(checkout);
            List<String> ids = write != null ? this.host.technical(write, board, checkout, requirements) : List.of();
            CheckoutSessions.writeDesign(checkout, narrative,
                    this.host.document(checkout).entries().stream().filter(entry -> ids.contains(entry.id())).toList());
        }
    }

    Optional<String> unconfirmed(BoardView board) {
        List<String> outlines = new ArrayList<>();
        for (CheckoutSessions.Recorded recorded : this.host.unconfirmedAsks(board)) {
            outlines.add(recorded.repository() + ":\n" + this.host.document(recorded.checkout()).outline(recorded.ask()));
        }
        return outlines.isEmpty() ? Optional.empty() : Optional.of(String.join("\n\n", outlines));
    }

    Optional<String> confirm(BoardView board) {
        List<String> reasons = new ArrayList<>();
        for (CheckoutSessions.Recorded recorded : this.host.unconfirmedAsks(board)) {
            String named = recorded.repository() + " " + recorded.ask();
            Optional<McpSyncClient> server = this.host.spec.client(recorded.checkout());
            if (server.isEmpty()) {
                reasons.add(named + ": its spec server did not start");
                continue;
            }
            try {
                SpecCalls.Standing standing = SpecCalls.confirm(server.get(), recorded.ask(),
                        this.host.document(recorded.checkout()).approvable(recorded.ask()), AgentId.REQUIREMENTS_CATALOG,
                        this.host.observer);
                if (!standing.ready()) {
                    reasons.add(named + " is not ready: " + String.join("; ", standing.reasons()));
                }
            }
            catch (SpecCalls.Refused ex) {
                reasons.add(named + ": " + ex.getMessage());
            }
        }
        return reasons.isEmpty() ? Optional.empty() : Optional.of(String.join("\n", reasons));
    }

    List<String> criteria(BoardView board) {
        String session = board.work().value();
        Map<Path, List<SpecDocument.Entry>> before = this.host.snapshots.getOrDefault(session, Map.of());
        List<String> lines = new ArrayList<>();
        for (Path checkout : this.host.checkouts.getOrDefault(session, List.of())) {
            lines.addAll(SpecCheckpoint.lines(CheckoutSessions.catalog(checkout), before.getOrDefault(checkout, List.of())));
        }
        return List.copyOf(lines);
    }

    /**
     * The requirements the catalogs held when the catalog step first opened them in this session.
     * With more than one checkout, each file is shown under its repository's name.
     */
    List<SpecDocument.Entry> existing(BoardView board) {
        String session = board.work().value();
        Map<Path, List<SpecDocument.Entry>> before = this.host.snapshots.getOrDefault(session, Map.of());
        List<Path> opened = this.host.checkouts.getOrDefault(session, List.of());
        List<SpecDocument.Entry> entries = new ArrayList<>();
        for (Path checkout : opened) {
            String repository = checkout.getFileName().toString();
            for (SpecDocument.Entry entry : before.getOrDefault(checkout, List.of())) {
                entries.add(opened.size() == 1 ? entry : new SpecDocument.Entry(entry.id(), entry.title(),
                        repository + "/" + entry.file(), entry.ask(), entry.wording(), entry.criteria()));
            }
        }
        return List.copyOf(entries);
    }

    String release() {
        return this.host.spec.release();
    }

    void remember(BoardView board) {
        for (Found repository : this.host.repositories(board, AgentId.REQUIREMENTS_CATALOG)) {
            Path checkout = Path.of(this.host.sandbox).resolve(board.work().value()).resolve(repository.name());
            this.host.memory.pin(board, checkout, repository.url(), repository.name());
        }
    }

}
