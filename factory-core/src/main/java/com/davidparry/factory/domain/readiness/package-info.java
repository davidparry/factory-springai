/**
 * Whether the requirements are ready to design from. The readiness agent returns a
 * {@link ReadinessVerdict} on a {@link RequirementsDocument}, and {@link ReadinessGuard} downgrades
 * READY without a cited acceptance criterion. {@link GoldenCase} is one of the saved cases a test
 * checks verdicts against; the running factory never reads them.
 */
@ApplicationModule(id = "readiness", displayName = "Readiness", allowedDependencies = {})
package com.davidparry.factory.domain.readiness;

import org.springframework.modulith.ApplicationModule;
