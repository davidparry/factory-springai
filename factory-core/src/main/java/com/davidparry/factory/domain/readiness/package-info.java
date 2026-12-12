/**
 * Whether the requirements are ready to design from, and the picture of the repository they are
 * designed against. {@link ArchitectureRecord} is that picture: the area index, the source
 * fingerprint, and the understanding hash. {@link ArchitectureBrief} is what later steps read.
 * {@link ArchitectureLayout} splits a large checkout into areas, and {@link AreaBrief} is one area
 * stored so a later step can read it on its own. The readiness agent returns a
 * {@link ReadinessVerdict} on a {@link RequirementsDocument}; {@link ReadinessGuard} downgrades READY
 * without a cited acceptance criterion, and {@link DecisionProposer} turns the newest verdict into a
 * long-term proposition that fades. {@link RequirementsProposer} keeps a READY verdict's requirements
 * as a pinned fact, and {@link RequirementsCatalog} is the file the next stage reads. {@link GoldenCase} is one of the saved cases a test checks
 * verdicts against; the running factory never reads them.
 */
@ApplicationModule(id = "readiness", displayName = "Readiness",
        allowedDependencies = { "agent", "longterm", "memory" })
package com.davidparry.factory.domain.readiness;

import org.springframework.modulith.ApplicationModule;
