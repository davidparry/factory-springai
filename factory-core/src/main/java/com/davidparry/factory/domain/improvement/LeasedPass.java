package com.davidparry.factory.domain.improvement;

import java.util.UUID;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * A pending pass a worker has leased. Another worker skips it until the lease ends or it is
 * released.
 */
public record LeasedPass(UUID id, WorkId work, RunStatus status, String metrics) {
}
