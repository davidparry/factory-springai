package com.davidparry.factory.domain.improvement;

import java.time.Instant;
import java.util.UUID;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * One recorded pass, as the admin API lists it. {@code state} is {@code OPEN} while the pass is
 * still being written, {@code PENDING} once it has stopped and is waiting to be judged, and
 * {@code JUDGED} after its judgments are stored. {@code status} is the factory status the pass
 * stopped in, or {@code null} while it is still open.
 */
public record PassView(UUID id, WorkId work, RunStatus status, String state, Instant opened, String metrics) {
}
