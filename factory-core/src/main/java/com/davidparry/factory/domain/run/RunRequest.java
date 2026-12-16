package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Starts or resumes the run for a work. The contexts are fixed at the first start; a resumed run
 * keeps the ones it started with. The owner and risk tier are recorded on that first start when
 * either is present. {@code application} is a local directory or a public git URL, fixed at the
 * first start the way the contexts are, and empty when the run names none.
 */
public record RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier, String application) {

    /** A request that names no application. */
    public RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier) {
        this(work, contexts, owner, riskTier, "");
    }

    /** A request that names no owner, no risk tier and no application. */
    public RunRequest(WorkId work, List<ContextId> contexts) {
        this(work, contexts, "", null, "");
    }

    public RunRequest {
        Objects.requireNonNull(work, "work");
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
        owner = owner == null ? "" : owner.trim();
        application = application == null ? "" : application.trim();
    }

    public static RunRequest of(WorkId work, ContextId... contexts) {
        return new RunRequest(work, List.of(contexts));
    }

    /** This request pointed at {@code application}. */
    public RunRequest at(String application) {
        return new RunRequest(this.work, this.contexts, this.owner, this.riskTier, application);
    }
}
