package com.davidparry.factory.domain.run;

import java.util.Locale;

/**
 * Where a request stands, worked out from the run's blackboard each time rather than stored:
 * answered, expired, closed because the run is final or has moved past it, or open.
 */
public enum HumanRequestStatus {

    OPEN, ANSWERED, EXPIRED, CLOSED;

    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }
}
