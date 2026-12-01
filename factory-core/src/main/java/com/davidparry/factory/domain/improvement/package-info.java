/**
 * A finished pass's replay and the judgment the improvement workflow makes of it. The factory run does not
 * wait for that judgment: it records the conversation and leaves the pass pending for a worker
 * outside the workflow.
 */
@ApplicationModule(id = "improvement", displayName = "Improvement",
        allowedDependencies = { "agent", "memory", "run" })
package com.davidparry.factory.domain.improvement;

import org.springframework.modulith.ApplicationModule;
