package com.davidparry.factory.specmcp.catalog;

import java.util.ArrayList;
import java.util.List;

/**
 * One requirement of a spec file, in the shape the file holds it. An ask preserves a request in the
 * user's words and derives requirements; every other entry is an actionable requirement, which one
 * scenario and one test can prove, and an entry without a {@code type} reads as one. A field that is
 * absent from the file is null, or an empty list, and stays out of the file when written back.
 */
public final class Requirement {

    /** The {@code type} of an entry that preserves a request and links what was derived from it. */
    public static final String ASK = "ask_requirement";

    /** The {@code type} of an entry one scenario and one test can prove. */
    public static final String ACTIONABLE = "actionable_requirement";

    public String id = "";

    public String title = "";

    public String status = "";

    public String story = "";

    public List<String> acceptanceCriteria = new ArrayList<>();

    public String featureFile;

    public List<String> productionFiles = new ArrayList<>();

    public String type;

    public String request;

    public String parent;

    public List<String> derived = new ArrayList<>();

    public Decomposition decomposition;

    public Acceptance acceptance;

    public List<Proposal> proposals = new ArrayList<>();

    public List<Question> questions = new ArrayList<>();

    /** Whether the status reads {@code pending}, in any ASCII case. */
    public boolean isPending() {
        return Words.equalsIgnoreAsciiCase(this.status, "pending");
    }

    /** Whether this entry preserves a request. */
    public boolean isAsk() {
        return ASK.equals(this.type);
    }

    /** A copy that shares nothing with this one. */
    public Requirement copy() {
        Requirement copy = new Requirement();
        copy.id = this.id;
        copy.title = this.title;
        copy.status = this.status;
        copy.story = this.story;
        copy.acceptanceCriteria = new ArrayList<>(this.acceptanceCriteria);
        copy.featureFile = this.featureFile;
        copy.productionFiles = new ArrayList<>(this.productionFiles);
        copy.type = this.type;
        copy.request = this.request;
        copy.parent = this.parent;
        copy.derived = new ArrayList<>(this.derived);
        copy.decomposition = this.decomposition == null ? null : this.decomposition.copy();
        copy.acceptance = this.acceptance;
        copy.proposals = new ArrayList<>(this.proposals.stream().map(Proposal::copy).toList());
        copy.questions = new ArrayList<>(this.questions.stream().map(Question::copy).toList());
        return copy;
    }
}
