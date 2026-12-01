package com.davidparry.factory.adapter.improvement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.adapter.improvement.LocalChanges.Prepared;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.PassView;

/**
 * Gives judgments that were stored before local branches existed a branch and a diff. It does not
 * append another replay turn. A publishable edit is committed; every edit still gets a diff.
 */
public final class LocalChangeBackfill {

    private static final Logger log = LoggerFactory.getLogger(LocalChangeBackfill.class);

    private final ImprovementStore store;

    private final LocalChanges local;

    public LocalChangeBackfill(ImprovementStore store, LocalChanges local) {
        this.store = store;
        this.local = local;
    }

    /** Walks the stored judgments once. A failure on one judgment leaves the others to be filled. */
    public void fill() {
        for (PassView pass : this.store.list()) {
            for (Judgment judgment : this.store.judgments(pass.id())) {
                try {
                    fill(pass, judgment);
                }
                catch (RuntimeException ex) {
                    log.warn("local change for pass {} was not stored ({})", pass.id(), ex.toString());
                }
            }
        }
    }

    private void fill(PassView pass, Judgment judgment) {
        String note = GitHubChangePublisher.remoteWarning(judgment.publishNote());
        String branch = judgment.branch();
        String diff = judgment.diff();
        if (judgment.changeKind().publishable() && branch == null && !judgment.edits().isEmpty()) {
            Prepared prepared = this.local.prepare(pass.work().value(), judgment.agent(), judgment.edits());
            branch = prepared.branch();
            if (prepared.diff() != null) {
                diff = prepared.diff();
            }
        }
        if (diff == null && !judgment.edits().isEmpty()) {
            diff = this.local.preview(judgment.edits());
        }
        if (same(note, judgment.publishNote()) && same(branch, judgment.branch()) && same(diff, judgment.diff())) {
            return;
        }
        this.store.replaceJudgment(pass.id(),
                judgment.withPublish(judgment.pullRequest(), note).withLocal(branch, diff));
    }

    private static boolean same(String left, String right) {
        return left == null ? right == null : left.equals(right);
    }
}
