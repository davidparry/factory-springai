package com.davidparry.factory.domain.design;

import java.util.List;

/**
 * Structured output of the design-risks agent: the risks the requirements imply, one string each.
 */
public record RiskList(List<String> risks) {

    public RiskList {
        risks = risks == null ? List.of() : List.copyOf(risks);
    }
}
