package com.davidparry.factory.domain.improvement;

import java.util.List;
import java.util.Objects;

/**
 * How one agent did on one pass, and what should change. {@code pullRequest} is set only when a
 * pull request was opened. {@code publishNote} says why one was not. {@code edits} are the files
 * the judgment proposed. {@code branch} is the local git branch that holds an accepted edit, and
 * {@code diff} is that change, kept even when no pull request was opened.
 */
public record Judgment(String agent, Verdict verdict, ChangeKind changeKind, String suggestion, List<FileEdit> edits,
        String pullRequest, String publishNote, String branch, String diff) {

    public Judgment(String agent, Verdict verdict, ChangeKind changeKind, String suggestion, List<FileEdit> edits,
            String pullRequest) {
        this(agent, verdict, changeKind, suggestion, edits, pullRequest, null, null, null);
    }

    public Judgment(String agent, Verdict verdict, ChangeKind changeKind, String suggestion, List<FileEdit> edits,
            String pullRequest, String publishNote) {
        this(agent, verdict, changeKind, suggestion, edits, pullRequest, publishNote, null, null);
    }

    public Judgment {
        if (agent == null || agent.isBlank()) {
            throw new IllegalArgumentException("A judgment needs the agent it judges");
        }
        Objects.requireNonNull(verdict, "verdict");
        Objects.requireNonNull(changeKind, "changeKind");
        if (suggestion == null || suggestion.isBlank()) {
            throw new IllegalArgumentException("A judgment needs its suggestion");
        }
        edits = edits == null ? List.of() : List.copyOf(edits);
        publishNote = blank(publishNote);
        branch = blank(branch);
        diff = blank(diff);
    }

    /** A judgment that explains the change and does not open a pull request. */
    public static Judgment instruction(String agent, Verdict verdict, String suggestion) {
        return new Judgment(agent, verdict, ChangeKind.INSTRUCTION, suggestion, List.of(), null, null);
    }

    /** The same judgment with the pull request that was opened, or the note explaining why not. */
    public Judgment withPublish(String pullRequest, String publishNote) {
        return new Judgment(this.agent, this.verdict, this.changeKind, this.suggestion, this.edits, pullRequest,
                publishNote, this.branch, this.diff);
    }

    /** The same judgment with the local branch and the diff of its file change. */
    public Judgment withLocal(String branch, String diff) {
        return new Judgment(this.agent, this.verdict, this.changeKind, this.suggestion, this.edits, this.pullRequest,
                this.publishNote, branch, diff);
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
