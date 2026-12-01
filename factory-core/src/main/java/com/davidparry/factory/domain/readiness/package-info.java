/**
 * Whether the requirements are ready to design from. The readiness agent returns a
 * {@link ReadinessVerdict} on a {@link RequirementsDocument}; {@link ReadinessGuard} downgrades READY
 * without a cited acceptance criterion, and {@link DecisionProposer} turns the newest verdict into a
 * long-term proposition that fades. {@link GoldenCase} is one of the saved cases a test checks
 * verdicts against; the running factory never reads them.
 */
@ApplicationModule(id = "readiness", displayName = "Readiness",
        allowedDependencies = { "agent", "longterm", "memory" })
package com.davidparry.factory.domain.readiness;

import org.springframework.modulith.ApplicationModule;
