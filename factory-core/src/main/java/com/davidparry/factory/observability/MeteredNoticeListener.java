package com.davidparry.factory.observability;

import java.util.Objects;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import com.davidparry.factory.adapter.human.NoticeListener;

/**
 * Counts each notice about a request on {@link AppMeters#HUMAN_NOTICE}, tagged with the inbox
 * {@code type}, the {@code outcome}, {@code delivered} or {@code failed}, and the last attempt's
 * {@code error}, such as {@code http-429} or {@code smtp-535}.
 */
public final class MeteredNoticeListener implements NoticeListener {

    private final MeterRegistry registry;

    public MeteredNoticeListener(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public void notice(String type, String outcome, String error) {
        Counter.builder(AppMeters.HUMAN_NOTICE)
                .description("Notices about a request for a person's decision, by inbox type and outcome")
                .tag("type", type)
                .tag("outcome", outcome)
                .tag("error", error)
                .register(this.registry)
                .increment();
    }
}
