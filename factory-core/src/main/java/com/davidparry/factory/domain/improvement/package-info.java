/**
 * A finished pass's replay and the judgment the improvement workflow makes of it. The factory run does not
 * wait for that judgment: it records the conversation and leaves the pass pending for a worker
 * outside the workflow. A {@link Finding} is one thing with room for improvement in the framework or
 * an application; {@link FindingStore} keeps them on a board of their own, and
 * {@link FindingCandidates} offers the open ones to later prompts.
 */
@ApplicationModule(id = "improvement", displayName = "Improvement",
        allowedDependencies = { "agent", "assurance", "memory", "model", "run" })
package com.davidparry.factory.domain.improvement;

import org.springframework.modulith.ApplicationModule;
