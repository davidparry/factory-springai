package com.davidparry.factory.adapter.improvement;

import java.util.List;

import com.davidparry.factory.domain.improvement.FileEdit;

/**
 * Puts an accepted file edit on a local git branch and always returns a diff. A missing remote
 * pull request does not skip this.
 */
public interface LocalChanges {

    /**
     * Commits {@code edits} on an {@code improve/} branch for {@code work} and {@code agent}. The
     * checkout, index, and current branch stay as they are. The diff is set even when the branch
     * could not be created.
     */
    Prepared prepare(String work, String agent, List<FileEdit> edits);

    /** A unified diff of {@code edits} against the files in the repository. No branch is created. */
    String preview(List<FileEdit> edits);

    /** The branch name, the unified diff, and a note when the branch was not created. */
    record Prepared(String branch, String diff, String note) {

        public static Prepared none() {
            return new Prepared(null, null, null);
        }

        public Prepared {
            branch = blank(branch);
            diff = blank(diff);
            note = blank(note);
        }

        private static String blank(String value) {
            return value == null || value.isBlank() ? null : value;
        }
    }

    /** Does nothing and returns no diff. Tests use this so they never touch a checkout. */
    static LocalChanges none() {
        return new LocalChanges() {

            @Override
            public Prepared prepare(String work, String agent, List<FileEdit> edits) {
                return Prepared.none();
            }

            @Override
            public String preview(List<FileEdit> edits) {
                return null;
            }
        };
    }
}
