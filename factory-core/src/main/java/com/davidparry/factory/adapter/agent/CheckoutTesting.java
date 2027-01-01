package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.davidparry.factory.adapter.readiness.ProjectCalls;
import com.davidparry.factory.adapter.readiness.SpecCalls;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.readiness.SpecDocument;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.domain.testing.TestSetupPlan;

import io.modelcontextprotocol.client.McpSyncClient;

/** Testing setup, scenarios, tests and reviews in a run's checkouts. */
final class CheckoutTesting {

    private final CheckoutSessions host;

    CheckoutTesting(CheckoutSessions host) {
        this.host = host;
    }

    ProjectFacts inspect(BoardView board) {
        AgentId step = AgentId.TESTS_SETUP;
        Map<String, String> urls = new HashMap<>();
        this.host.repositories(board, step).forEach(found -> urls.putIfAbsent(found.name(), found.url()));
        List<ProjectFacts.Checkout> inspected = new ArrayList<>();
        for (Path checkout : this.host.destinations(board, step)) {
            String repository = checkout.getFileName().toString();
            String url = urls.getOrDefault(repository, "");
            Optional<McpSyncClient> server = this.host.spec.client(checkout);
            try {
                inspected.add(server.isPresent()
                        ? ProjectCalls.inspect(server.get(), repository, url, step, this.host.observer)
                        : CheckoutSessions.uninspected(repository, url, this.host.spec.require(checkout).orElse(CheckoutSessions.NO_SERVER)));
            }
            catch (SpecCalls.Refused ex) {
                inspected.add(CheckoutSessions.uninspected(repository, url, ex.getMessage()));
            }
        }
        return new ProjectFacts(inspected);
    }

    void rememberFacts(BoardView board, ProjectFacts facts) {
        facts.checkouts().forEach(checkout -> this.host.projects.remember(board, checkout.url(), checkout));
    }

    List<SpecRequirement> written(BoardView board) {
        List<SpecRequirement> found = new ArrayList<>();
        for (CheckoutSessions.Line line : CheckoutSessions.lines(board)) {
            Path checkout = this.host.checkout(board, line.repository());
            if (Files.isRegularFile(CheckoutSessions.catalog(checkout))) {
                SpecDocument document = this.host.document(checkout);
                List<String> derived = document.derived(line.ask());
                document.entries().stream().filter(entry -> derived.contains(entry.id()))
                        .forEach(entry -> found.add(new SpecRequirement(line.repository(), entry.id(), entry.title(),
                                entry.criteria())));
            }
        }
        return List.copyOf(found);
    }

    void beginTests(BoardView board, StepKey step) {
        this.host.takeBack(board, step);
        this.host.steps.put(board.work().value(), step);
    }

    /** Restores the journal {@code step} keeps for each checkout the run's facts name, then removes its folder. */
    void takeBack(BoardView board, StepKey step) {
        Path folder = this.host.journalDirectory(board, this.host.journals(board, step));
        RuntimeException failure = null;
        for (ProjectFacts.Checkout checkout : ProjectFacts.newest(board).checkouts()) {
            try {
                Path kept = this.host.journalDirectory(board, folder.resolve(DeliveryCheckout.segment(checkout.repository())));
                this.host.journals.remove(kept);
                if (Files.isDirectory(kept)) {
                    CheckoutJournal.open(this.host.checkout(board, checkout.repository()), kept).undo();
                }
            }
            catch (RuntimeException ex) {
                if (failure == null) {
                    failure = ex;
                }
                else {
                    failure.addSuppressed(ex);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
        CheckoutJournal.drop(folder);
    }

    void endTests(BoardView board) {
        Path folder = this.host.journalDirectory(board, this.host.journals(board));
        this.host.steps.remove(board.work().value());
        this.host.journals.keySet().removeIf(kept -> kept.startsWith(folder));
        CheckoutJournal.drop(folder);
    }

    /**
     * Applies each choice through its checkout's spec server, after copying the unit's build file and
     * test resources, the files a recipe changes; the server reports each file it wrote.
     */
    List<String> applySetup(BoardView board, TestSetupPlan plan) {
        AgentId step = AgentId.TESTS_SETUP;
        ProjectFacts facts = ProjectFacts.newest(board);
        List<String> applied = new ArrayList<>();
        for (TestSetupPlan.Choice choice : plan.choices()) {
            ProjectFacts.Target target = CheckoutSessions.target(facts, choice.repository(), choice.unit());
            Path checkout = this.host.checkout(board, target.repository());
            CheckoutJournal journal = this.host.journal(board, checkout);
            journal.note(target.unit().build().file());
            target.unit().layout().testResources().forEach(journal::noteTree);
            ProjectCalls.Applied done = this.host.write(board, checkout,
                    server -> ProjectCalls.apply(server, choice, step, this.host.observer));
            done.changed().forEach(journal::changed);
            applied.add(target.repository() + " " + target.unit().id() + ": " + choice.recipe()
                    + (done.added().isEmpty() ? "" : " added " + String.join(", ", done.added()))
                    + (done.changed().isEmpty() ? "; nothing changed" : "; wrote " + String.join(", ", done.changed())));
        }
        return List.copyOf(applied);
    }

    void writeScenarios(BoardView board, ScenarioDraft draft) {
        AgentId step = AgentId.TESTS_SCENARIOS;
        ProjectFacts facts = ProjectFacts.newest(board);
        Set<Path> written = new LinkedHashSet<>();
        for (ScenarioDraft.Feature feature : draft.features()) {
            Path checkout = this.host.checkout(board, CheckoutSessions.target(facts, feature.repository(), feature.unit()).repository());
            CheckoutJournal journal = this.host.journal(board, checkout);
            boolean exists = Files.exists(checkout.resolve(feature.path()));
            journal.note(feature.path());
            this.host.write(board, checkout, server -> {
                if (!exists) {
                    ProjectCalls.feature(server, feature.path(), feature.name(), step, this.host.observer);
                }
                for (ScenarioDraft.Scenario scenario : feature.scenarios()) {
                    ProjectCalls.scenario(server, feature.path(), scenario, step, this.host.observer);
                }
                return feature.path();
            });
            written.add(checkout);
        }
        for (Path checkout : written) {
            String refusal = this.host.write(board, checkout, server -> Objects.requireNonNullElse(this.host.invalid(server, step), ""));
            if (!refusal.isEmpty()) {
                this.host.takeBack(board);
                throw CheckoutSessions.refused(checkout, refusal);
            }
        }
    }

    void writeTests(BoardView board, RedTests tests) {
        AgentId step = AgentId.TESTS_UNIT;
        ProjectFacts facts = ProjectFacts.newest(board);
        for (RedTests.Stub stub : tests.stubs()) {
            ProjectFacts.Target target = CheckoutSessions.target(facts, stub.repository(), stub.unit());
            Path checkout = this.host.checkout(board, target.repository());
            CheckoutJournal journal = this.host.journal(board, checkout);
            journal.changed(this.host.write(board, checkout,
                    server -> ProjectCalls.stub(server, target.unit().id(), stub, step, this.host.observer)));
        }
        for (RedTests.Members members : tests.members()) {
            ProjectFacts.Target target = CheckoutSessions.target(facts, members.repository(), members.unit());
            Path checkout = this.host.checkout(board, target.repository());
            CheckoutJournal journal = this.host.journal(board, checkout);
            target.unit().layout().production().stream().filter(root -> root.endsWith("java"))
                    .forEach(root -> journal.note(root + "/" + members.type().replace('.', '/') + ".java"));
            journal.changed(this.host.write(board, checkout,
                    server -> ProjectCalls.members(server, target.unit().id(), members, step, this.host.observer)));
        }
        for (RedTests.TestFile file : tests.files()) {
            ProjectFacts.Target target = CheckoutSessions.target(facts, file.repository(), file.unit());
            Path checkout = this.host.checkout(board, target.repository());
            this.host.journal(board, checkout).note(file.path());
            this.host.write(board, checkout, server -> {
                ProjectCalls.source(server, target.unit().id(), file.path(), file.content(), step, this.host.observer);
                return file.path();
            });
        }
    }

    List<String> undefinedSteps(BoardView board, ScenarioDraft draft) {
        AgentId step = AgentId.TESTS_UNIT;
        ProjectFacts facts = ProjectFacts.newest(board);
        Map<ProjectFacts.Target, Set<String>> features = new LinkedHashMap<>();
        for (ScenarioDraft.Feature feature : draft.features()) {
            facts.target(feature.repository(), feature.unit()).ifPresent(target -> features
                    .computeIfAbsent(target, key -> new LinkedHashSet<>()).add(feature.path()));
        }
        List<String> undefined = new ArrayList<>();
        for (Map.Entry<ProjectFacts.Target, Set<String>> entry : features.entrySet()) {
            ProjectFacts.Target target = entry.getKey();
            Path checkout = this.host.checkout(board, target.repository());
            Optional<McpSyncClient> server = this.host.spec.client(checkout);
            List<String> found;
            try {
                found = server.isPresent() ? ProjectCalls.undefined(server.get(), target.unit().id(),
                        List.copyOf(entry.getValue()), step, this.host.observer)
                        : List.of(this.host.spec.require(checkout).orElse(CheckoutSessions.NO_SERVER));
            }
            catch (SpecCalls.Refused ex) {
                found = List.of(ex.getMessage());
            }
            found.forEach(line -> undefined.add(target.repository() + " " + target.unit().id() + ": " + line));
        }
        return List.copyOf(undefined);
    }

    /** A refused run takes back what the attempt wrote, as a refused write does. */
    TestRun runTests(BoardView board, ProjectFacts.Target target, String kind) {
        AgentId step = TestRun.RED.equals(kind) ? AgentId.TESTS_UNIT : AgentId.TESTS_SETUP;
        Path checkout = this.host.checkout(board, target.repository());
        if (this.host.spec.client(checkout).isEmpty()) {
            return TestRun.unverified(target.repository(), target.unit().id(), kind,
                    List.of(this.host.spec.require(checkout).orElse(CheckoutSessions.NO_SERVER)));
        }
        return this.host.write(board, checkout,
                server -> ProjectCalls.run(server, target.repository(), target.unit().id(), kind, step, this.host.observer));
    }


    /** Whether the type's Java source is under one of the unit's production roots, in its checkout as it is now. */
    boolean typeExists(BoardView board, ProjectFacts.Target target, String type) {
        Path checkout = this.host.checkout(board, target.repository()).toAbsolutePath().normalize();
        String source = type.replace('.', '/') + ".java";
        return target.unit().layout().production().stream()
                .map(root -> checkout.resolve(root).resolve(source).normalize())
                .anyMatch(file -> file.startsWith(checkout) && Files.isRegularFile(file));
    }

    /** The spec server's outline of the unit, as the JSON it replies with, or why it gave none. */
    String outline(BoardView board, ProjectFacts.Target target, List<String> packages, List<String> types) {
        Path checkout = this.host.checkout(board, target.repository());
        Optional<McpSyncClient> server = this.host.spec.client(checkout);
        if (server.isEmpty()) {
            return this.host.spec.require(checkout).orElse(CheckoutSessions.NO_SERVER);
        }
        try {
            return ProjectCalls.outline(server.get(), target.unit().id(), packages, types, AgentId.ARCHITECTURE_REVIEW,
                    this.host.observer);
        }
        catch (SpecCalls.Refused ex) {
            return ex.getMessage();
        }
    }

    /** Rewrites the end of each design checkout's technical design, which the design step wrote, if it is there. */
    void recordReview(BoardView board, List<String> resolved) {
        StringBuilder section = new StringBuilder(CheckoutSessions.REVIEW).append("\n\nWhat the architecture reviews found before they"
                + " approved the design and the tests. Each finding was changed in the round that followed, unless a"
                + " person let it stand:\n\n");
        resolved.forEach(line -> section.append("- ").append(line).append('\n'));
        for (Path checkout : this.host.destinations(board, AgentId.DESIGN_TECHNICAL)) {
            Path file = checkout.resolve("design").resolve("technical-design.md");
            if (!Files.isRegularFile(file)) {
                continue;
            }
            try {
                String text = Files.readString(file);
                int earlier = text.indexOf("\n" + CheckoutSessions.REVIEW + "\n");
                Files.writeString(file, (earlier < 0 ? text : text.substring(0, earlier)).stripTrailing() + "\n\n"
                        + section);
            }
            catch (IOException ex) {
                throw new IllegalStateException("Could not write the architecture review into " + file, ex);
            }
        }
    }

}
