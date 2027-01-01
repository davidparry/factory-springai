package com.davidparry.factory.adapter.assurance;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.assurance.Judged;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.Severity;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.improvement.Finding;
import com.davidparry.factory.domain.improvement.FindingStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.RepositoryUrls;
import com.davidparry.factory.domain.run.ApplicationLocator;
import com.davidparry.factory.domain.run.RunBoard;

/**
 * Turns what judges, reviewers, gates and triage found into findings. Keeping a finding never fails
 * the run that taught it.
 */
public final class Lessons {

    private static final Logger log = LoggerFactory.getLogger(Lessons.class);

    static final int TITLE = 120;

    private final FindingStore store;

    public Lessons(FindingStore store) {
        this.store = store;
    }

    /** The application a run works on: its repository, its locator, its client, or the work itself. */
    public static String scope(RunBoard board) {
        return RepositoryUrls.in(board.view()).stream().map(RepositoryUrls.Found::url).findFirst()
                .or(() -> board.application().map(ApplicationLocator::value))
                .or(board::clientId).orElse(board.work().value());
    }

    /** A rejection is a weakness of the agent; a first-time acceptance verifies earlier ones. */
    void judged(WorkId work, Judged judged, boolean retried) {
        String title = judged.agent() + " output falls short of its rubric";
        if (!judged.accepted()) {
            report(Finding.open(Finding.Category.FRAMEWORK, Finding.FACTORY, judged.agent(), title, judged.judge(),
                    work.value(), String.join("; ", judged.assessment().deficiencies()), Severity.MEDIUM,
                    "The step needs another attempt or stops.", String.join("; ", judged.assessment().remediation()),
                    judged.agent() + " output scores at least " + judged.assessment().threshold() + " first time"));
        }
        else if (!retried) {
            reassess(Finding.FACTORY, judged.agent(), judged.judge(), List.of());
        }
    }

    /** Security findings of medium severity or worse. The baseline reassesses those it made before. */
    void reviewed(String scope, String work, SecurityReport report) {
        String source = "security.review/" + report.checkpoint();
        List<Finding> found = report.review().about("").stream()
                .filter(finding -> finding.level().compareTo(Severity.MEDIUM) <= 0)
                .map(finding -> Finding.open(Finding.Category.APPLICATION, scope, "security/" + finding.area(),
                        cut(finding.title()), source, work, finding.evidence(), finding.level(),
                        "Weakens the security of " + scope, finding.remediation(),
                        "A later security review no longer finds: " + cut(finding.title())))
                .toList();
        if (SecurityReport.BASELINE.equals(report.checkpoint())) {
            quietly(() -> this.store.reassessAll(scope, source, found));
            return;
        }
        found.forEach(this::report);
    }

    void violated(WorkId work, String agent, Violation violation) {
        report(Finding.open(Finding.Category.FRAMEWORK, Finding.FACTORY, agent,
                agent + " broke a " + violation.kind() + " check", "runtime-checks", work.value(), violation.detail(),
                Severity.of(violation.severity()), "The run stopped or went on with doubtful evidence.",
                "Find why " + agent + " broke the check and correct the step or its prompt.",
                agent + " passes the " + violation.kind() + " check"));
    }

    /** A step that failed for good. */
    void failed(WorkId work, String agent, String reason) {
        report(Finding.open(Finding.Category.FRAMEWORK, Finding.FACTORY, agent, agent + " fails with " + reason,
                "gate", work.value(), reason, Severity.MEDIUM, "Runs stop at " + agent + ".",
                "Find why " + agent + " fails with " + reason + ".", agent + " no longer fails with " + reason));
    }

    void triaged(WorkId work, Judgment judgment) {
        if (judgment.verdict() == Verdict.MET) {
            reassess(Finding.FACTORY, judgment.agent(), "improvement.triage", List.of());
            return;
        }
        report(Finding.open(Finding.Category.FRAMEWORK, Finding.FACTORY, judgment.agent(),
                judgment.agent() + " needs a " + judgment.changeKind().code() + " change", "improvement.triage",
                work.value(), "Triage judged a pass " + judgment.verdict().code(),
                judgment.verdict() == Verdict.MISSED ? Severity.HIGH : Severity.MEDIUM,
                "Runs fall short at " + judgment.agent() + ".", judgment.suggestion(),
                "Triage judges a later pass met"));
    }

    private static String cut(String text) {
        return text.substring(0, Math.min(text.length(), TITLE));
    }

    private void report(Finding finding) {
        quietly(() -> this.store.report(finding));
    }

    private void reassess(String scope, String area, String source, List<Finding> found) {
        quietly(() -> this.store.reassess(scope, area, source, found));
    }

    private static void quietly(Runnable write) {
        try {
            write.run();
        }
        catch (RuntimeException failed) {
            log.warn("A finding was not kept ({})", failed.getClass().getSimpleName());
        }
    }
}
