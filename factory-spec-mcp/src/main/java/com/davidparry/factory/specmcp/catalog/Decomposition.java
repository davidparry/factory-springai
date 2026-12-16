package com.davidparry.factory.specmcp.catalog;

/**
 * Where an ask's decomposition stands: whose acceptance counts, whether the split of the request is
 * finished, whether the user confirmed it covers the request, the fingerprint of the request it was
 * made from, and the readiness recomputed from the ask's children on every write.
 */
public final class Decomposition {

    public Mode mode = Mode.AUTOMATIC;

    public State state = State.OPEN;

    public boolean confirmed;

    public String fingerprint = "";

    public boolean ready;

    /** A copy that shares nothing with this one. */
    public Decomposition copy() {
        Decomposition copy = new Decomposition();
        copy.mode = this.mode;
        copy.state = this.state;
        copy.confirmed = this.confirmed;
        copy.fingerprint = this.fingerprint;
        copy.ready = this.ready;
        return copy;
    }

    /** Whether acceptance is the rules' to grant or the user's. */
    public enum Mode implements Wire {
        AUTOMATIC, INTERACTIVE
    }

    /** Whether the split of the request has been declared finished. */
    public enum State implements Wire {
        OPEN, COMPLETE
    }
}
