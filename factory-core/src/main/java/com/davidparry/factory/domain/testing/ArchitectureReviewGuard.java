package com.davidparry.factory.domain.testing;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Checks the architecture review. Its verdict is approved with no finding, or revise with at least
 * one; each finding says what it is about, a kind that fits that, the requirement it concerns, the
 * problem and the change, once, and a finding that the code belongs on or duplicates an existing type
 * names that type as its home. Against the board, each finding points at something this run wrote: a
 * scenario of the newest draft, a stub, a method added to a type that exists, or a test file of the
 * unit step's newest output. Its requirement is one this run wrote in that checkout, and its home a
 * production type of that unit, one the facts list or whose source is there, so the review cannot
 * invent one. Whether the review is final is the factory's to say, so whatever the agent put there is
 * dropped. This checks what the review points at, not whether it is right. A review that breaks a
 * rule fails the attempt as {@code schema-invalid}.
 */
public final class ArchitectureReviewGuard implements OutputGuard<ArchitectureReview> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("architecture-review-guard");

    private static final Pattern QUALIFIED = Pattern.compile("[A-Za-z_$][\\w$]*(\\.[A-Za-z_$][\\w$]*)+");

    private final ProjectSessions sessions;

    /** A guard that reads the requirements this run wrote, and whether a type exists, through {@code sessions}. */
    public ArchitectureReviewGuard(ProjectSessions sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    @Override
    public ArchitectureReview verify(ArchitectureReview output) {
        ArchitectureReview checked = Objects.requireNonNull(output, "review").marked(false);
        if (!ArchitectureReview.APPROVED.equals(checked.verdict()) && !ArchitectureReview.REVISE.equals(checked.verdict())) {
            throw rejected("the verdict is approved or revise, not \"" + checked.verdict() + "\"");
        }
        if (checked.approved() != checked.findings().isEmpty()) {
            throw rejected(checked.approved() ? "an approved review has no findings; give revise with them, or approve"
                    + " with none" : "a review that asks for changes names at least one finding");
        }
        Set<String> given = new HashSet<>();
        for (ArchitectureReview.Finding finding : checked.findings()) {
            if (!ArchitectureReview.TARGETS.contains(finding.target())) {
                throw rejected("a finding is about one of " + String.join(", ", ArchitectureReview.TARGETS) + ", not \""
                        + finding.target() + "\"");
            }
            List<String> kinds = ArchitectureReview.SCENARIO.equals(finding.target()) ? ArchitectureReview.SCENARIO_KINDS
                    : ArchitectureReview.CODE_KINDS;
            if (!kinds.contains(finding.kind())) {
                throw rejected("a finding about a " + finding.target() + " is one of " + String.join(", ", kinds)
                        + ", not \"" + finding.kind() + "\"");
            }
            if (finding.ref().isEmpty() || finding.requirementId().isEmpty() || finding.problem().isEmpty()
                    || finding.change().isEmpty()) {
                throw rejected("the " + finding.kind() + " finding on \"" + finding.ref() + "\" needs what it points at,"
                        + " the requirement it concerns, the problem and the change");
            }
            if (ArchitectureReview.HOMED.contains(finding.kind()) && finding.home().isEmpty()) {
                throw rejected("the " + finding.kind() + " finding on " + finding.ref() + " names, as its home, the"
                        + " existing type the code belongs on");
            }
            if (!finding.home().isEmpty() && !QUALIFIED.matcher(finding.home()).matches()) {
                throw rejected("the home \"" + finding.home() + "\" is not a fully qualified Java type name");
            }
            if (!given.add(finding.target() + " " + finding.ref() + " " + finding.kind())) {
                throw rejected("the " + finding.kind() + " finding on " + finding.ref() + " is given twice");
            }
        }
        return checked;
    }

    @Override
    public ArchitectureReview verify(ArchitectureReview output, BoardView board) {
        ArchitectureReview checked = verify(output);
        Objects.requireNonNull(board, "board");
        ProjectFacts facts = ProjectFacts.newest(board);
        ScenarioDraft draft = newest(board, AgentId.TESTS_SCENARIOS, ScenarioDraft.class)
            .orElseGet(() -> new ScenarioDraft(List.of()));
        RedTests tests = newest(board, AgentId.TESTS_UNIT, RedTests.class)
            .orElseGet(() -> new RedTests(List.of(), List.of(), null));
        List<SpecRequirement> requirements = checked.findings().isEmpty() ? List.of() : this.sessions.written(board);
        for (ArchitectureReview.Finding finding : checked.findings()) {
            ProjectFacts.Target target = pointed(finding, draft, tests)
                .flatMap(written -> TestTargets.testable(facts, written.repository(), written.unit()))
                .orElseThrow(() -> rejected("the finding points at the " + finding.target() + " \"" + finding.ref()
                        + "\", which this run did not write; " + hint(finding.target())));
            TestTargets.find(requirements, target.repository(), finding.requirementId())
                .orElseThrow(() -> rejected("the finding on " + finding.ref() + " cites " + finding.requirementId()
                        + ", which this run did not write in " + target.repository() + "; cite one of "
                        + TestTargets.ids(requirements, target.repository())));
            if (!finding.home().isEmpty() && !target.unit().productionTypes().contains(finding.home())
                    && !this.sessions.typeExists(board, target, finding.home())) {
                throw rejected("the home " + finding.home() + " is not a production type of unit " + target.unit().id()
                        + "; name a type the unit has, as the facts or the outline give it");
            }
        }
        return checked;
    }

    /** Where what a finding points at was written: its checkout and unit, if this run wrote it. */
    private static Optional<Written> pointed(ArchitectureReview.Finding finding, ScenarioDraft draft, RedTests tests) {
        String ref = finding.ref();
        return switch (finding.target()) {
            case ArchitectureReview.SCENARIO -> draft.scenarios().stream()
                .filter(placed -> ref.equals(placed.feature().path() + "#" + placed.scenario().name()))
                .map(placed -> new Written(placed.feature().repository(), placed.feature().unit())).findFirst();
            case "stub" -> tests.stubs().stream().filter(stub -> ref.equals(stub.type()))
                .map(stub -> new Written(stub.repository(), stub.unit())).findFirst();
            case "member" -> tests.members().stream()
                .filter(members -> members.methods().stream().anyMatch(method -> ref.equals(members.type() + "#"
                        + method.name())))
                .map(members -> new Written(members.repository(), members.unit())).findFirst();
            default -> tests.files().stream().filter(file -> ref.equals(file.path()))
                .map(file -> new Written(file.repository(), file.unit())).findFirst();
        };
    }

    private static String hint(String target) {
        return switch (target) {
            case ArchitectureReview.SCENARIO -> "a scenario is its feature file's path, # and its name, as the draft"
                    + " gives them";
            case "stub" -> "a stub is its fully qualified type";
            case "member" -> "a method is the fully qualified type it was added to, # and its name";
            default -> "a test is its file's path";
        };
    }

    /** The output of the newest success of {@code agent}'s steps on {@code board}, whatever its round. */
    private static <T> Optional<T> newest(BoardView board, AgentId agent, Class<T> type) {
        for (MemoryEntry entry : board.entries(MemoryId.ATTEMPTS, StepAttempt.class).reversed()) {
            StepAttempt attempt = board.decode(entry, StepAttempt.class);
            if (attempt.succeeded() && agent.value().equals(attempt.agent())) {
                return Optional.of(board.decode(new MemoryEntry(entry.work(), entry.sequence(), entry.slice(),
                        attempt.outputType(), attempt.output(), entry.producer(), entry.recordedAt(), false), type));
            }
        }
        return Optional.empty();
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }

    /** The checkout and unit something the run wrote is in. */
    private record Written(String repository, String unit) {
    }
}
