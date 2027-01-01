package com.davidparry.factory.domain.delivery;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;

/** Structural checks on what the models propose, against the independently collected inputs. */
public final class DeliveryChecks {

    private static final String JAVA_SOURCE_ROOT = "src/main/java/";
    private static final String JAVA_IDENTIFIER = "\\p{javaJavaIdentifierStart}\\p{javaJavaIdentifierPart}*";
    private static final Pattern JAVA_PACKAGE = Pattern.compile(JAVA_IDENTIFIER + "(?:[./]" + JAVA_IDENTIFIER + ")*");
    private static final Pattern TEST_IMPORT = Pattern.compile(
            "(?m)^[ \\t]*import[ \\t]+(?:static[ \\t]+)?(?:org\\.junit|org\\.mockito|org\\.assertj|io\\.cucumber)\\b");

    private DeliveryChecks() {
    }

    public static void draft(DeliveryBrief brief, DevelopmentDraft draft) {
        if (draft.blocker() != null) {
            if (!draft.edits().isEmpty() || !known(brief, draft.blocker()) || !text(draft.blocker().feedback())) {
                throw invalid("A blocker must name one reviewed artifact and the correction it needs, with no edits");
            }
            return;
        }
        Set<Reference> named = new HashSet<>();
        Set<Reference> paths = new HashSet<>();
        for (DevelopmentDraft.Edit edit : draft.edits()) {
            boolean unit = brief.project().target(edit.repository(), edit.unit()).filter(target -> brief.tests().runs()
                    .stream().anyMatch(run -> same(run, target))).isPresent();
            if (!unit || !text(edit.path()) || !text(edit.content()) || edit.requirementIds().isEmpty()
                    || !paths.add(new Reference(edit.repository(), edit.path()))) {
                throw invalid("Each edit must name a unique source file in a reviewed unit and the requirements it serves");
            }
            for (String id : edit.requirementIds()) {
                Reference ref = new Reference(edit.repository(), id);
                if (!requirements(brief).contains(ref)) {
                    throw invalid("An edit names a requirement outside its checkout's approved delivery");
                }
                named.add(ref);
            }
            if (productionTestImport(edit.path(), edit.content())) {
                throw invalid("A production Java edit must not import a test framework");
            }
        }
        if (draft.edits().isEmpty() || !named.containsAll(requirements(brief))) {
            throw invalid("The edits do not cover every reviewed requirement");
        }
    }

    /** Checks all citations against the candidate and returns the review with actual checkout paths. */
    public static DeliveryReview review(DeliveryBrief brief, DeliveryEvidence evidence, DeliveryReview review) {
        Set<Reference> requirements = new HashSet<>();
        Set<Reference> files = new HashSet<>();
        List<DeliveryReview.Finding> verified = new ArrayList<>();
        int index = 0;
        for (DeliveryReview.Finding finding : review.findings()) {
            String prefix = "Each finding must cite a changed file, one of its requirements and a reviewed RED test. "
                    + "Finding " + ++index + ": ";
            DeliveryEvidence.Change change = changedFile(evidence, finding, prefix);
            if (!change.requirementIds().contains(finding.requirementId())) {
                throw invalid(prefix + "requirementId must be one of " + change.requirementIds());
            }
            if (!redTests(brief.tests().runs(), change).contains(finding.test())) {
                throw invalid(prefix + "test is not a recorded RED outcome for this file's repository and unit");
            }
            if (!text(finding.explanation())) {
                throw invalid(prefix + "explanation is blank");
            }
            requirements.add(new Reference(finding.repository(), finding.requirementId()));
            files.add(new Reference(change.repository(), change.path()));
            verified.add(new DeliveryReview.Finding(change.repository(), finding.requirementId(), change.path(),
                    finding.test(), finding.explanation()));
        }
        if (review.approved()) {
            List<String> missingRequirements = missing(requirements(brief), requirements);
            List<String> missingFiles = missing(evidence.changes().stream()
                    .map(change -> new Reference(change.repository(), change.path())).toList(), files);
            List<String> details = new ArrayList<>();
            if (!missingRequirements.isEmpty()) {
                details.add("missing requirementIds: " + String.join(", ", missingRequirements));
            }
            if (!missingFiles.isEmpty()) {
                details.add("missing changed files: " + String.join(", ", missingFiles));
            }
            if (!details.isEmpty() || review.findings().isEmpty()) {
                throw invalid((details.isEmpty() ? "findings is empty" : String.join("; ", details))
                        + ". Approval must explain evidence for every changed file and requirement");
            }
        }
        else if (review.findings().isEmpty()) {
            throw invalid("A rejection needs a concrete finding; approval needs evidence for every changed file and requirement");
        }
        return new DeliveryReview(review.approved(), verified, review.assessment());
    }

    private static DeliveryEvidence.Change changedFile(DeliveryEvidence evidence, DeliveryReview.Finding finding,
            String prefix) {
        List<DeliveryEvidence.Change> repository = evidence.changes().stream()
                .filter(change -> change.repository().equals(finding.repository())).toList();
        for (DeliveryEvidence.Change change : repository) {
            if (change.path().equals(finding.path())) {
                return change;
            }
        }
        JavaSource citation = javaSource(finding.path());
        if (citation != null) {
            List<DeliveryEvidence.Change> matches = repository.stream()
                    .filter(change -> citation.equals(javaSource(change.path()))).limit(2).toList();
            if (matches.size() == 1) {
                return matches.getFirst();
            }
            if (matches.size() > 1) {
                throw invalid(prefix + "repository/path matches more than one changed file; cite the exact path");
            }
        }
        throw invalid(prefix + "repository/path does not identify a changed file");
    }

    /** Only package separators can differ; repository, source root and file name are never inferred. */
    private static @Nullable JavaSource javaSource(@Nullable String path) {
        if (path == null || !path.endsWith(".java")) {
            return null;
        }
        int root = path.lastIndexOf(JAVA_SOURCE_ROOT);
        int packageStart = root + JAVA_SOURCE_ROOT.length();
        int file = path.lastIndexOf('/');
        if (root < 0 || (root > 0 && path.charAt(root - 1) != '/') || file <= packageStart) {
            return null;
        }
        String packages = path.substring(packageStart, file);
        if (!JAVA_PACKAGE.matcher(packages).matches()) {
            return null;
        }
        return new JavaSource(path.substring(0, packageStart), packages.replace('/', '.'), path.substring(file + 1));
    }

    private static List<String> missing(Iterable<Reference> expected, Set<Reference> cited) {
        Set<String> missing = new TreeSet<>();
        expected.forEach(ref -> {
            if (!cited.contains(ref)) {
                missing.add(ref.repository() + ":" + ref.value());
            }
        });
        return List.copyOf(missing);
    }

    public static boolean same(TestRun run, ProjectFacts.Target target) {
        return run.repository().equals(target.repository()) && run.unit().equals(target.unit().id());
    }

    static List<String> redTests(List<TestRun> runs, DeliveryEvidence.Change change) {
        return runs.stream().filter(run -> run.repository().equals(change.repository()) && run.unit().equals(change.unit()))
                .flatMap(run -> run.outcomes().stream()).filter(TestRun.Outcome::failed).map(TestRun.Outcome::test)
                .distinct().sorted().toList();
    }

    private static boolean known(DeliveryBrief brief, DevelopmentDraft.Blocker blocker) {
        return switch (blocker.target()) {
            case REQUIREMENT -> requirements(brief).contains(new Reference(blocker.repository(), blocker.ref()));
            case SCENARIO -> brief.scenarios().scenarios().stream().anyMatch(placed ->
                    placed.feature().repository().equals(blocker.repository())
                            && placed.scenario().name().equals(blocker.ref()));
            case TEST -> brief.tests().files().stream().anyMatch(file ->
                    file.repository().equals(blocker.repository()) && file.path().equals(blocker.ref()));
            case null -> false;
        };
    }

    private static Set<Reference> requirements(DeliveryBrief brief) {
        Set<Reference> references = new HashSet<>();
        for (SpecRequirement requirement : brief.requirements()) {
            references.add(new Reference(requirement.repository(), requirement.id()));
        }
        return references;
    }

    private static boolean text(String value) {
        return value != null && !value.isBlank();
    }

    /** A production Java file under {@code src/main} whose replacement imports a test framework. */
    static boolean productionTestImport(String path, String content) {
        String normalized = path.replace('\\', '/');
        return normalized.endsWith(".java")
                && (normalized.startsWith("src/main/") || normalized.contains("/src/main/"))
                && TEST_IMPORT.matcher(content).find();
    }

    private static StepFailureException invalid(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }

    private record Reference(String repository, String value) {
    }

    private record JavaSource(String root, String packages, String file) {
    }
}
