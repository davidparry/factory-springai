package com.davidparry.factory.adapter.assurance;

import com.davidparry.factory.domain.assurance.Judged;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.Violation;

/** Hears what assurance decided, for metrics. */
public interface AssuranceListener {

    AssuranceListener NONE = new AssuranceListener() {
    };

    default void judged(Judged judged) {
    }

    /** A judge gave no assessment; {@code reason} is a reason code. */
    default void unjudged(String agent, String reason) {
    }

    default void reviewed(SecurityReport report) {
    }

    default void violated(Violation violation) {
    }
}
