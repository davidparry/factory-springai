package com.davidparry.factory.domain.agent;

/**
 * How an agent is allowed to use a model, which decides temperature and which configured model it
 * gets. Several agents can share one role (every design-branch agent shares {@link #DESIGN}).
 */
public enum ModelRole {

    /** Produces the component draft, risks and task plan. The stronger, more expensive model. */
    DESIGN,

    /**
     * Reviewers and judges of architecture: the design review, the architecture review and the
     * delivery review. Temperature is left to the model, as {@link #DESIGN} leaves it: a configured
     * value is honoured, and none is pinned.
     */
    REVIEW,

    /**
     * The judge: produces the readiness verdict, the traceability check and the memory selector's
     * choices. Must be reproducible, so its temperature is pinned to zero and configuration cannot
     * raise it.
     */
    DECISION;

    static final double DETERMINISTIC = 0.0;

    static final double DEFAULT_DESIGN_TEMPERATURE = 0.2;

    /**
     * Resolves the temperature actually sent to the provider.
     *
     * <p>A judge that is allowed to sample is a judge whose verdict cannot be reproduced from the
     * same requirements, so {@link #DECISION} ignores whatever is configured. This is a rule in
     * code rather than a comment in a YAML file precisely so that it cannot be edited away.
     */
    public double resolveTemperature(Double configured) {
        if (this == DECISION) {
            return DETERMINISTIC;
        }
        return configured != null ? configured : DEFAULT_DESIGN_TEMPERATURE;
    }
}
