package com.davidparry.factory.adapter.llm;

import java.util.Comparator;
import java.util.List;

/**
 * How a category orders its models before each call, set as {@code factory.models.<category>.strategy}.
 * Models that are cooling down go last in the configured order, and with
 * {@code factory.models.routing.budget-aware} a model near its budget goes behind the rest; the
 * strategy orders the rest and the models near a budget, each group apart. Ties keep the configured
 * order.
 */
public enum RoutingStrategy {

    /**
     * The configured order: the agent's own model, then the category's default when the agent runs
     * on another, then the category's fallbacks.
     */
    ORDERED,

    /**
     * The lowest estimated cost first, at the prices in each profile. Models without prices follow
     * the priced ones, and models the request does not fit go last.
     */
    CHEAPEST,

    /**
     * The smallest usable window that holds the request first, so a bigger request moves up to a
     * bigger window. A model the request does not fit goes last.
     */
    BEST_FIT;

    private static final Comparator<CallEstimate> FITTING_FIRST = Comparator.comparing(estimate -> !estimate.fits());

    List<CallEstimate> order(List<CallEstimate> models) {
        Comparator<CallEstimate> order = switch (this) {
            case ORDERED -> null;
            case CHEAPEST -> FITTING_FIRST.thenComparing(estimate -> !estimate.model().profile().priced())
                    .thenComparingLong(CallEstimate::costMicros);
            case BEST_FIT -> FITTING_FIRST.thenComparingInt(estimate -> estimate.fits() ? estimate.usable() : 0);
        };
        return order == null ? models : models.stream().sorted(order).toList();
    }
}
