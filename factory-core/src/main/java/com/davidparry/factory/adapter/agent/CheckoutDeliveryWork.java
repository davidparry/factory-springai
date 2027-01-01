package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.davidparry.factory.adapter.readiness.ProjectCalls;
import com.davidparry.factory.adapter.readiness.SpecCalls;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.readiness.SpecDocument;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;

import io.modelcontextprotocol.client.McpSyncClient;

/** Production edits, verification and requirement marks in a run's checkouts. */
final class CheckoutDeliveryWork {

    private final CheckoutSessions host;

    CheckoutDeliveryWork(CheckoutSessions host) {
        this.host = host;
    }

    DeliveryEvidence applyDelivery(BoardView board, DevelopmentDraft draft) {
        return this.host.deliveryWrite(board, () -> {
            ProjectFacts facts = ProjectFacts.newest(board);
            Map<String, Path> roots = this.host.deliveryRoots(board, facts);
            List<CheckoutSessions.PreparedEdit> prepared = CheckoutSessions.prepareEdits(draft, facts, roots, TestRun.recorded(board));
            for (CheckoutSessions.PreparedEdit edit : prepared) {
                if (!Objects.equals(edit.before(), DeliveryCheckout.content(edit.root(), edit.path()))) {
                    throw DeliveryCheckout.invalid("a delivery file no longer has its original content");
                }
                this.host.journal(board, edit.root()).noteDelivery(edit.path());
                DeliveryCheckout.replace(edit.root(), edit.path(), edit.draft().content());
            }
            List<DeliveryEvidence.Change> changes = new ArrayList<>();
            for (CheckoutSessions.PreparedEdit edit : prepared) {
                String after = DeliveryCheckout.content(edit.root(), edit.path());
                if (!edit.draft().content().equals(after)) {
                    throw DeliveryCheckout.invalid("a delivery file does not contain its proposed replacement");
                }
                changes.add(new DeliveryEvidence.Change(edit.draft().repository(), edit.draft().unit(),
                        edit.path().toString(), edit.before(), after, edit.draft().requirementIds()));
            }
            return new DeliveryEvidence(DeliveryCheckout.fingerprint(roots, facts), changes);
        });
    }

    String deliveryFingerprint(BoardView board) {
        ProjectFacts facts = ProjectFacts.newest(board);
        try {
            return DeliveryCheckout.fingerprint(this.host.deliveryRoots(board, facts), facts);
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not fingerprint the delivery checkouts", ex);
        }
    }

    TestRun verifyDelivery(BoardView board, ProjectFacts.Target target) {
        ProjectFacts.Target known = CheckoutSessions.deliveryTarget(ProjectFacts.newest(board), target.repository(), target.unit().id());
        Path checkout = this.host.checkout(board, known.repository());
        // Check the working root before starting a process in it.
        try {
            this.host.deliveryRoot(board, known.repository());
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not open the checkout for delivery verification", ex);
        }
        Optional<McpSyncClient> server = this.host.spec.client(checkout);
        if (server.isEmpty()) {
            return TestRun.unverified(known.repository(), known.unit().id(), TestRun.BUILD,
                    List.of(this.host.spec.require(checkout).orElse(CheckoutSessions.NO_SERVER)));
        }
        try {
            return ProjectCalls.run(server.get(), known.repository(), known.unit().id(), TestRun.BUILD,
                    AgentId.BUILD_CHECK, this.host.observer);
        }
        catch (SpecCalls.Refused ex) {
            throw CheckoutSessions.refused(checkout, ex.getMessage());
        }
    }

    void markDelivered(BoardView board, List<SpecRequirement> requirements) {
        this.host.deliveryWrite(board, () -> {
            Map<String, Path> roots = this.host.deliveryRoots(board, ProjectFacts.newest(board));
            Map<String, Set<String>> marks = new LinkedHashMap<>();
            for (SpecRequirement requirement : requirements) {
                if (!roots.containsKey(requirement.repository())) {
                    throw DeliveryCheckout.invalid("no inspected checkout has the requirement to deliver");
                }
                marks.computeIfAbsent(requirement.repository(), unused -> new LinkedHashSet<>()).add(requirement.id());
            }
            // Snapshot every catalog, including files without requirements, before the first server writes.
            for (Map.Entry<String, Set<String>> entry : marks.entrySet()) {
                Path root = roots.get(entry.getKey());
                DeliveryCheckout.checkedFile(root, Path.of("requirements/requirements.json"));
                SpecDocument catalog = this.host.document(root);
                Set<String> actionable = catalog.entries().stream().filter(found -> !found.ask())
                        .map(SpecDocument.Entry::id).collect(Collectors.toSet());
                if (!actionable.containsAll(entry.getValue())) {
                    throw DeliveryCheckout.invalid("the catalog does not have an actionable requirement to deliver");
                }
                CheckoutJournal journal = this.host.journal(board, root);
                for (String file : catalog.files()) {
                    journal.noteDelivery(DeliveryCheckout.relative("requirements/" + file));
                }
            }
            for (Map.Entry<String, Set<String>> entry : marks.entrySet()) {
                // Use the ordinary spec-session key; a relative sandbox path may already have a live server.
                Path checkout = this.host.checkout(board, entry.getKey());
                this.host.markDelivered(checkout, entry.getValue());
            }
            return null;
        });
    }

}
