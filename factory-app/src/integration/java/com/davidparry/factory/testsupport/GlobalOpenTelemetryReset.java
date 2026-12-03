package com.davidparry.factory.testsupport;

import io.opentelemetry.api.GlobalOpenTelemetry;
import org.springframework.boot.context.event.ApplicationStartingEvent;
import org.springframework.context.ApplicationListener;

/**
 * Clears OpenTelemetry's JVM-wide instance as each application starts. Embabel's observability
 * registers its SDK there, which a JVM allows only once, and the tests start one application after
 * another in the same JVM, some while an earlier one is still open.
 */
public final class GlobalOpenTelemetryReset implements ApplicationListener<ApplicationStartingEvent> {

    @Override
    public void onApplicationEvent(ApplicationStartingEvent event) {
        GlobalOpenTelemetry.resetForTest();
    }
}
