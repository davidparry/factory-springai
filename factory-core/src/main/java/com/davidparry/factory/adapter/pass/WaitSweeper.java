package com.davidparry.factory.adapter.pass;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcess;

import com.davidparry.factory.adapter.memory.SnapshotIndex;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.Runs;

/**
 * Ends the wait of every run whose request for a person expired unanswered. An Embabel wait has no
 * deadline of its own, so this sweep resumes each such run, which settles its request as expired
 * and escalates the run.
 */
public final class WaitSweeper {

    private static final Logger log = LoggerFactory.getLogger(WaitSweeper.class);

    private final SnapshotIndex index;

    private final AgentPlatform platform;

    private final HumanDesk desk;

    private final Runs runs;

    private final Executor executor;

    public WaitSweeper(SnapshotIndex index, AgentPlatform platform, HumanDesk desk, Runs runs, Executor executor) {
        this.index = Objects.requireNonNull(index, "index");
        this.platform = Objects.requireNonNull(platform, "platform");
        this.desk = Objects.requireNonNull(desk, "desk");
        this.runs = Objects.requireNonNull(runs, "runs");
        this.executor = Objects.requireNonNull(executor, "executor");
    }

    /** Resumes the run of every overdue request; returns how many it found. */
    public int sweep() {
        List<AgentProcess> waiting = this.index.waiting().stream()
                .map(this.platform::getAgentProcess)
                .filter(Objects::nonNull)
                .toList();
        List<WorkId> expired = this.desk.expire(waiting);
        for (WorkId work : expired) {
            this.executor.execute(() -> {
                try {
                    this.runs.resume(work);
                }
                catch (RuntimeException ex) {
                    log.warn("Could not resume run {} after its request expired: {}", work.value(), ex.toString());
                }
            });
        }
        return expired.size();
    }
}
