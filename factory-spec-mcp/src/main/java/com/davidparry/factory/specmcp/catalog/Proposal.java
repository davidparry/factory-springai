package com.davidparry.factory.specmcp.catalog;

import java.util.ArrayList;
import java.util.List;

/**
 * One requirement proposed for an ask, accepted or not. An accepted proposal names the requirement it
 * became; the others are the record of what was proposed and why it is not in the spec.
 */
public final class Proposal {

    public long number;

    public String title = "";

    public String story = "";

    public List<String> acceptanceCriteria = new ArrayList<>();

    public String fingerprint = "";

    public Status status = Status.PENDING;

    public String requirement;

    public String reason;

    public List<String> findings = new ArrayList<>();

    /** A copy that shares nothing with this one. */
    public Proposal copy() {
        Proposal copy = new Proposal();
        copy.number = this.number;
        copy.title = this.title;
        copy.story = this.story;
        copy.acceptanceCriteria = new ArrayList<>(this.acceptanceCriteria);
        copy.fingerprint = this.fingerprint;
        copy.status = this.status;
        copy.requirement = this.requirement;
        copy.reason = this.reason;
        copy.findings = new ArrayList<>(this.findings);
        return copy;
    }

    /** Where a proposal stands. */
    public enum Status implements Wire {

        /** Proposed and not yet decided, or accepted once and then reworded. */
        PENDING,

        /** A requirement of the spec, named in {@code requirement}. */
        ACCEPTED,

        /** Turned down and waiting on a revision; it keeps the ask from being ready. */
        REJECTED,

        /** Put out of scope; it does not keep the ask from being ready. */
        EXCLUDED
    }
}
