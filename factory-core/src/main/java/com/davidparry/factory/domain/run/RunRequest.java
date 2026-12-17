package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Starts or resumes the run for a work. The contexts are fixed at the first start; a resumed run
 * keeps the ones it started with. The owner and risk tier are recorded on that first start when
 * either is present. {@code application} is the optional locator of the tree the technical design
 * reads, also fixed at that first start. Callers that omit it leave it blank. {@code publishTo}
 * names the contexts the run asks to add what it learned to, fixed at the first start too; a
 * {@link PublicationPolicy} decides what the run writes to.
 */
public record RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier,
        String application, List<ContextId> publishTo) {

    /** A request that names no owner, no risk tier and no application. */
    public RunRequest(WorkId work, List<ContextId> contexts) {
        this(work, contexts, "", null, "");
    }

    /** A request that names no application. */
    public RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier) {
        this(work, contexts, owner, riskTier, "");
    }

    /** A request that asks to publish nowhere in particular. */
    public RunRequest(WorkId work, List<ContextId> contexts, String owner, RiskTier riskTier, String application) {
        this(work, contexts, owner, riskTier, application, List.of());
    }

    public RunRequest {
        Objects.requireNonNull(work, "work");
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
        owner = owner == null ? "" : owner.trim();
        application = application == null ? "" : application.strip();
        publishTo = publishTo == null ? List.of() : List.copyOf(publishTo);
    }

    public static RunRequest of(WorkId work, ContextId... contexts) {
        return new RunRequest(work, List.of(contexts));
    }
}
