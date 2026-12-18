package com.davidparry.factory.domain.testing;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;

/**
 * Checks the unit step's tests and stubs before anything is written. Each test file is a Java source
 * under a test root of a unit the factory tests, within the spec server's size limit, written once,
 * listing requirements this run wrote; each stub is a qualified class or interface that is not already
 * a production type; each set of methods for a type that exists names a qualified type of a unit the
 * factory tests that is not also a new stub, once, with at least one method; and every requirement
 * has a unit test tagged {@code @Tag("REQ-...")}. Whether the type exists, and lacks the methods, the
 * spec server decides when it adds them. Whatever run the agent put in its output is dropped, since
 * only the factory's run counts. Output that breaks a rule fails the attempt as {@code schema-invalid}.
 */
public final class RedTestsGuard implements OutputGuard<RedTests> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("red-tests-guard");

    /** The largest test source the spec server writes. */
    public static final int MAX_BYTES = 128 * 1024;

    private static final Pattern QUALIFIED = Pattern.compile("[A-Za-z_$][\\w$]*(\\.[A-Za-z_$][\\w$]*)+");

    private final Function<BoardView, List<SpecRequirement>> written;

    /** A guard that reads the requirements this run wrote through {@code written}. */
    public RedTestsGuard(Function<BoardView, List<SpecRequirement>> written) {
        this.written = Objects.requireNonNull(written, "written");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    @Override
    public RedTests verify(RedTests output) {
        RedTests checked = Objects.requireNonNull(output, "tests").withRun(null);
        if (checked.files().isEmpty()) {
            throw rejected("the step needs a test file");
        }
        Set<String> paths = new HashSet<>();
        for (RedTests.TestFile file : checked.files()) {
            String path = file.path();
            if (!path.endsWith(".java") || path.startsWith("/") || path.contains("\\")
                    || List.of(path.split("/")).contains("..")) {
                throw rejected("the test file \"" + path + "\" is not a relative path to a Java source");
            }
            int bytes = file.content().getBytes(StandardCharsets.UTF_8).length;
            if (file.content().isBlank() || bytes > MAX_BYTES) {
                throw rejected("the test file " + path + " is " + bytes + " bytes; a test source has some content and "
                        + "at most " + MAX_BYTES);
            }
            if (!paths.add(file.repository() + " " + path)) {
                throw rejected("the test file " + path + " is written twice");
            }
        }
        Set<String> types = new HashSet<>();
        for (RedTests.Stub stub : checked.stubs()) {
            if (!QUALIFIED.matcher(stub.type()).matches()) {
                throw rejected("the stub \"" + stub.type() + "\" is not a fully qualified Java type name");
            }
            if (!"class".equals(stub.kind()) && !"interface".equals(stub.kind())) {
                throw rejected("the stub " + stub.type() + " is a " + stub.kind() + "; a stub is a class or an interface");
            }
            if (!types.add(stub.repository() + " " + stub.type())) {
                throw rejected("the stub " + stub.type() + " is written twice");
            }
        }
        Set<String> extended = new HashSet<>();
        for (RedTests.Members members : checked.members()) {
            if (!QUALIFIED.matcher(members.type()).matches()) {
                throw rejected("the methods for \"" + members.type() + "\" do not name a fully qualified Java type");
            }
            if (members.methods().isEmpty()) {
                throw rejected("the entry for " + members.type() + " adds no method; give at least one or leave it out");
            }
            if (types.contains(members.repository() + " " + members.type())) {
                throw rejected(members.type() + " is a new stub; give its methods in the stub");
            }
            if (!extended.add(members.repository() + " " + members.type())) {
                throw rejected("the methods for " + members.type() + " are given twice; give them in one entry");
            }
        }
        return checked;
    }

    @Override
    public RedTests verify(RedTests output, BoardView board) {
        RedTests checked = verify(output);
        Objects.requireNonNull(board, "board");
        ProjectFacts facts = ProjectFacts.newest(board);
        List<SpecRequirement> requirements = this.written.apply(board);
        if (requirements.isEmpty()) {
            throw rejected("this run wrote no requirement for the tests to cover");
        }
        Set<String> tagged = new HashSet<>();
        for (RedTests.TestFile file : checked.files()) {
            ProjectFacts.Target target = target(facts, file.repository(), file.unit(), "the test file " + file.path());
            List<String> roots = target.unit().layout().tests();
            if (roots.stream().noneMatch(root -> file.path().startsWith(root + "/"))) {
                throw rejected("the test file " + file.path() + " is not under " + String.join(" or ", roots)
                        + ", the test sources of unit " + target.unit().id());
            }
            for (String id : file.requirementIds()) {
                TestTargets.find(requirements, target.repository(), id)
                    .orElseThrow(() -> rejected("the test file " + file.path() + " names " + id + ", which this run "
                            + "did not write in " + target.repository() + "; name one of "
                            + TestTargets.ids(requirements, target.repository())));
            }
            file.tagged().forEach(id -> tagged.add(target.repository() + " " + id));
        }
        for (RedTests.Stub stub : checked.stubs()) {
            ProjectFacts.Target target = target(facts, stub.repository(), stub.unit(), "the stub " + stub.type());
            if (target.unit().productionTypes().contains(stub.type())) {
                throw rejected(stub.type() + " is already a type of unit " + target.unit().id() + "; a stub is only "
                        + "ever a new type, so test the one that is there");
            }
        }
        for (RedTests.Members members : checked.members()) {
            target(facts, members.repository(), members.unit(), "the methods for " + members.type());
        }
        for (SpecRequirement requirement : TestTargets.tested(facts, requirements)) {
            if (!tagged.contains(requirement.repository() + " " + requirement.id())) {
                throw rejected(requirement.id() + " has no unit test tagged @Tag(\"" + requirement.id() + "\") in a "
                        + "file that lists it");
            }
        }
        return checked;
    }

    private static ProjectFacts.Target target(ProjectFacts facts, String repository, String unit, String what) {
        return TestTargets.testable(facts, repository, unit)
            .orElseThrow(() -> rejected(what + " names unit " + unit + ", which is not one the factory tests"));
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
