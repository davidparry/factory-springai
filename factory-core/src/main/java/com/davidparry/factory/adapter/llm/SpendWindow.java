package com.davidparry.factory.adapter.llm;

import java.time.Duration;

/**
 * The rolling windows token and cost budgets cap spend over, for a model or for one agent on it. A
 * month is 30 days.
 */
public enum SpendWindow {

    MINUTE(Duration.ofMinutes(1)), DAY(Duration.ofDays(1)), MONTH(Duration.ofDays(30));

    private final Duration length;

    SpendWindow(Duration length) {
        this.length = length;
    }

    public Duration length() {
        return this.length;
    }
}
