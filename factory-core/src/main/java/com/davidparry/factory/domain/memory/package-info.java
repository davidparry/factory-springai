/**
 * The board agents share for one piece of work, and the memory contexts that outlive it. A
 * {@link com.davidparry.factory.domain.memory.MemoryStore} keeps an append-only log of typed
 * entries per {@link com.davidparry.factory.domain.memory.WorkId}, read by slice, that an agent
 * writes to only after its output guard has passed; a
 * {@link com.davidparry.factory.domain.memory.ContextRepository} keeps what runs learn across
 * works. Adapters implement both ports; the domain names the slices and types.
 * {@link com.davidparry.factory.domain.memory.RequirementIds} reads the ids a requirements text
 * defines, for the guards that check an answer against them.
 */
@ApplicationModule(id = "memory", displayName = "Board", allowedDependencies = "model")
package com.davidparry.factory.domain.memory;

import org.springframework.modulith.ApplicationModule;
