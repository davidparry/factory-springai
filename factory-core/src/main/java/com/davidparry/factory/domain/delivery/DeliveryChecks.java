package com.davidparry.factory.domain.delivery;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;

/** Structural checks on what the models propose, against the independently collected inputs. */
public final class DeliveryChecks {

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
        }
        if (draft.edits().isEmpty() || !named.containsAll(requirements(brief))) {
            throw invalid("The edits do not cover every reviewed requirement");
        }
    }

    public static void review(DeliveryBrief brief, DeliveryEvidence evidence, DeliveryReview review) {
        Set<Reference> requirements = new HashSet<>();
        Set<Reference> files = new HashSet<>();
        for (DeliveryReview.Finding finding : review.findings()) {
            boolean changed = evidence.changes().stream().anyMatch(change -> change.repository().equals(finding.repository())
                    && change.path().equals(finding.path()) && change.requirementIds().contains(finding.requirementId())
                    && failingTest(brief.tests().runs(), change, finding.test()));
            if (!changed || !text(finding.explanation())) {
                throw invalid("Each finding must cite a changed file, one of its requirements and a reviewed RED test");
            }
            requirements.add(new Reference(finding.repository(), finding.requirementId()));
            files.add(new Reference(finding.repository(), finding.path()));
        }
        if (review.findings().isEmpty() || (review.approved() && (!requirements.containsAll(requirements(brief))
                || evidence.changes().stream().anyMatch(change -> !files.contains(new Reference(change.repository(),
                        change.path())))))) {
            throw invalid("Approval must explain evidence for every changed file and requirement");
        }
    }

    public static boolean same(TestRun run, ProjectFacts.Target target) {
        return run.repository().equals(target.repository()) && run.unit().equals(target.unit().id());
    }

    private static boolean failingTest(List<TestRun> runs, DeliveryEvidence.Change change, String test) {
        return runs.stream().filter(run -> run.repository().equals(change.repository()) && run.unit().equals(change.unit()))
                .flatMap(run -> run.outcomes().stream()).anyMatch(outcome -> outcome.failed() && outcome.test().equals(test));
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

    private static StepFailureException invalid(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }

    private record Reference(String repository, String value) {
    }
}
