/**
 * What each step of a finished run did and how it ended. The {@link EpisodeRecorder} writes an
 * {@link Episode} for every step from the run's memory job, off the pass, into an
 * {@link EpisodeRepository} that keeps them apart by tenant, factory, project, agent and contract
 * version. {@link EpisodeCandidates} offers an agent whose pack reads episodes the earlier ones the
 * {@link RepresentativeSelector} picks: as many different outcomes as the limit holds, not only the
 * newest.
 */
@ApplicationModule(id = "episodic", displayName = "Episodes",
        allowedDependencies = { "agent", "memory", "model", "run" })
package com.davidparry.factory.domain.episodic;

import org.springframework.modulith.ApplicationModule;
