/**
 * The names the factory's memory is read by: the {@link com.davidparry.factory.domain.memory.WorkId}
 * a run's process is keyed by, the {@link com.davidparry.factory.domain.memory.ContextId} of a
 * memory context that outlives runs, and who put an object on a run's blackboard. Embabel keeps the
 * blackboard and the contexts; the backends store them.
 */
@ApplicationModule(id = "memory", displayName = "Memory", allowedDependencies = {})
package com.davidparry.factory.domain.memory;

import org.springframework.modulith.ApplicationModule;
