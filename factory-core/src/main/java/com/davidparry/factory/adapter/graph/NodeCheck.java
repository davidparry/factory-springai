package com.davidparry.factory.adapter.graph;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.Severity;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.route.RouteSteps;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;

/**
 * The checks a pass makes around one step: what it needs before it runs, whether the move is one
 * the route allows, whether a success was recorded, whether a tool returned a usable result, and
 * whether a step that writes a checkout left the file it should.
 */
final class NodeCheck {

    private NodeCheck() {
    }

    /** Violations visible before {@code step} runs. */
    static List<Violation> before(RunBoard board, AgentId step) {
        List<Violation> found = new ArrayList<>();
        AgentId needed = RouteSteps.needs(step);
        if (!needed.equals(step) && board.succeeded(StepKey.of(needed, 1)).isEmpty()) {
            found.add(new Violation(Violation.PRECONDITION, Severity.HIGH.code(), step.value(),
                    needed.value() + " has not succeeded"));
        }
        board.newestSuccess().map(recorded -> recorded.attempt().agent()).flatMap(AgentId::named)
                .filter(from -> !RouteSteps.allows(from, step))
                .ifPresent(from -> found.add(new Violation(Violation.TRANSITION, Severity.MEDIUM.code(), step.value(),
                        "from " + from.value() + " to " + step.value())));
        return List.copyOf(found);
    }

    /**
     * Violations visible after {@code step} ran. A success that was not recorded, a tool result that
     * is empty or withheld, and a checkout write the step did not leave.
     */
    static List<Violation> after(RunBoard board, AgentId step, StepKey key, AttemptReport report, Path sandbox) {
        List<Violation> found = new ArrayList<>();
        Optional<RecordedAttempt> last = board.attempts(key).reversed().stream().findFirst();
        if (last.isPresent() && last.get().attempt().succeeded() && board.succeeded(key).isEmpty()) {
            found.add(new Violation(Violation.POSTCONDITION, Severity.HIGH.code(), step.value(),
                    key.value() + " succeeded and was not kept"));
        }
        if (last.isEmpty()) {
            found.add(new Violation(Violation.POSTCONDITION, Severity.MEDIUM.code(), step.value(),
                    key.value() + " recorded no attempt"));
        }
        if (report != null) {
            report.toolCalls().stream().filter(NodeCheck::doubtful).limit(1).forEach(call -> found.add(
                    new Violation(Violation.TOOL_RESULT, Severity.LOW.code(), step.value(),
                            "A tool returned nothing or was withheld: " + call)));
        }
        found.addAll(sideEffects(board, step, sandbox));
        return List.copyOf(found);
    }

    /** A tool result that is empty, or that the screen withheld. */
    static boolean doubtful(String call) {
        int at = call.indexOf(" -> ");
        if (at < 0) {
            return true;
        }
        String result = call.substring(at + 4).strip();
        return result.isEmpty() || result.equals("null") || result.contains("the screen withheld");
    }

    private static List<Violation> sideEffects(RunBoard board, AgentId step, Path sandbox) {
        if (sandbox == null || !kept(board, step)) {
            return List.of();
        }
        Path work = sandbox.resolve(board.work().value());
        if (!Files.isDirectory(work)) {
            return List.of();
        }
        List<Path> checkouts = checkouts(work);
        if (checkouts.isEmpty()) {
            return List.of();
        }
        List<Violation> found = new ArrayList<>();
        if (AgentId.REQUIREMENTS_CATALOG.equals(step)) {
            missing(checkouts, Path.of("requirements", "requirements.json"), step, found,
                    "the catalog step left no requirements catalog");
        }
        if (AgentId.DESIGN_TECHNICAL.equals(step)) {
            missing(checkouts, Path.of("design", "technical-design.md"), step, found,
                    "the technical design step left no design file");
        }
        if (AgentId.DEVELOPMENT_IMPLEMENT.equals(step)) {
            board.newestSuccess().filter(recorded -> recorded.attempt().agent().equals(step.value()))
                    .ifPresent(recorded -> {
                        try {
                            DevelopmentDraft draft = board.output(recorded, DevelopmentDraft.class);
                            if (draft.blocker() == null
                                    && (draft.evidence() == null || draft.evidence().changes().isEmpty())) {
                                found.add(new Violation(Violation.SIDE_EFFECT, Severity.HIGH.code(), step.value(),
                                        "implementation succeeded and left no delivery evidence"));
                            }
                        }
                        catch (RuntimeException ex) {
                            found.add(new Violation(Violation.SIDE_EFFECT, Severity.HIGH.code(), step.value(),
                                    "implementation succeeded and left no delivery evidence"));
                        }
                    });
        }
        return found;
    }

    private static boolean kept(RunBoard board, AgentId step) {
        return board.newestSuccess().filter(recorded -> recorded.attempt().agent().equals(step.value())).isPresent();
    }

    private static void missing(List<Path> checkouts, Path relative, AgentId step, List<Violation> found,
            String detail) {
        for (Path checkout : checkouts) {
            if (!Files.isRegularFile(checkout.resolve(relative))) {
                found.add(new Violation(Violation.SIDE_EFFECT, Severity.HIGH.code(), step.value(),
                        checkout.getFileName() + ": " + detail));
            }
        }
    }

    private static List<Path> checkouts(Path work) {
        try (Stream<Path> children = Files.list(work)) {
            return children.filter(path -> Files.isDirectory(path) && !path.getFileName().toString().startsWith("."))
                    .toList();
        }
        catch (IOException ex) {
            return List.of();
        }
    }
}
