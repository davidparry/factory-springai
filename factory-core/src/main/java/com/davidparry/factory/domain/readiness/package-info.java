/**
 * Whether the requirements are ready to design from, and the picture of the repository they are
 * designed against. {@link ArchitectureRecord} is that picture: the area index, the source
 * fingerprint, and the understanding hash. {@link ArchitectureBrief} is what later steps read, and
 * {@link ArchitectureBriefGuard} fails a survey that wrote no narrative.
 * {@link ArchitectureLayout} splits a large checkout into areas, and {@link AreaBrief} is one area
 * stored so a later step can read it on its own. The readiness agent returns a
 * {@link ReadinessVerdict} on a {@link RequirementsDocument}; {@link ReadinessGuard} downgrades READY
 * without a cited acceptance criterion, and {@link DecisionProposer} turns the newest verdict into a
 * long-term proposition that fades. {@link RequirementsProposer} keeps a READY verdict's requirements
 * as a pinned fact, and {@link RequirementsCatalog} is the file the next stage reads.
 * {@link CatalogGuard} fails a {@link CatalogDraft} with no criterion, a criterion with no text or
 * with a scenario that lacks a given, a when or a then, a scenario stated twice, an id two criteria
 * share, or a number the requirements already give other text. {@link GoldenCase} is one of the
 * saved cases a test checks verdicts against, and the running factory replays them as its canary on
 * every profile but {@code local}. {@link SessionRepositories} is the run's checkouts, which the
 * testing steps work in too.
 */
@ApplicationModule(id = "readiness", displayName = "Readiness",
        allowedDependencies = { "agent", "assurance", "delivery", "design", "longterm", "memory", "testing" })
package com.davidparry.factory.domain.readiness;

import org.springframework.modulith.ApplicationModule;
