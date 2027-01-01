package com.davidparry.factory.adapter.human;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.ApprovalResumeJobs;
import com.davidparry.factory.domain.run.HumanDesk;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunStatus;

/** Both answer APIs and the recovery worker submit through the same coordinator. */
public final class ApprovalResumeCoordinator {

    private static final Logger LOG = LoggerFactory.getLogger(ApprovalResumeCoordinator.class);

    private final ApprovalResumeJobs jobs;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final PassLocks locks;

    private final RunDriver runs;

    private final Executor executor;

    private final Set<WorkId> scheduled = ConcurrentHashMap.newKeySet();

    public ApprovalResumeCoordinator(MemoryStore memory, MemoryCodec codec, PassLocks locks, RunDriver runs,
            Executor executor) {
        this.jobs = new ApprovalResumeJobs(memory, codec);
        this.memory = memory;
        this.codec = codec;
        this.locks = Objects.requireNonNull(locks, "locks");
        this.runs = Objects.requireNonNull(runs, "runs");
        this.executor = Objects.requireNonNull(executor, "executor");
    }

    /** A recorded or replayed answer wakes its work without changing the desk's result. */
    public void wake(HumanDesk.Decided decided) {
        switch (decided) {
            case HumanDesk.Decided.Recorded recorded -> wake(recorded.found().work());
            case HumanDesk.Decided.Replayed replayed -> wake(replayed.found().work());
            default -> { }
        }
    }

    private void wake(WorkId work) {
        submit(work, () -> this.jobs.indexed().stream().filter(entry -> entry.work().equals(work)).toList());
    }

    /** Schedules work left by a previous process or an unsuccessful execution in this one. */
    public void retryPending() {
        Map<WorkId, List<ApprovalResumeJobs.Indexed>> byWork = new LinkedHashMap<>();
        for (ApprovalResumeJobs.Indexed entry : this.jobs.indexed()) {
            byWork.computeIfAbsent(entry.work(), ignored -> new ArrayList<>()).add(entry);
        }
        byWork.forEach((work, entries) -> submit(work, () -> entries));
    }

    private void submit(WorkId work, Supplier<List<ApprovalResumeJobs.Indexed>> entries) {
        if (!this.scheduled.add(work)) {
            return;
        }
        try {
            this.executor.execute(() -> {
                try {
                    // A pass lock may itself advance the board head. Do not acquire it just to
                    // inspect a reservation whose decision still has a valid expected head.
                    List<ApprovalResumeJobs.Indexed> pending = entries.get().stream()
                            .filter(entry -> !this.jobs.awaitingAppend(entry))
                            .toList();
                    if (!pending.isEmpty()) {
                        this.locks.withLock(work, () -> {
                            RunBoard board = new RunBoard(this.memory, this.codec, work);
                            pending.forEach(entry -> resume(board, entry));
                            return null;
                        });
                    }
                }
                catch (RuntimeException ex) {
                    LOG.warn("Approval resume did not finish: work={}", work, ex);
                }
                finally {
                    this.scheduled.remove(work);
                }
            });
        }
        catch (RuntimeException ex) {
            this.scheduled.remove(work);
            LOG.warn("Approval resume could not be scheduled: work={}", work, ex);
        }
    }

    private void resume(RunBoard board, ApprovalResumeJobs.Indexed entry) {
        ApprovalResumeJobs.State state = this.jobs.state(entry);
        String request = entry.job().request();
        if (state == ApprovalResumeJobs.State.COMMITTED && needsResume(board, request)) {
            // The configured driver reenters the same PassLocks on this thread.
            this.runs.run(RunRequest.of(board.work()));
            if (needsResume(board, request)) {
                return;
            }
        }
        this.jobs.clear(entry);
    }

    private static boolean needsResume(RunBoard board, String requestId) {
        List<HumanRequest> requests = board.humanRequests();
        if (requests.isEmpty() || !requests.getLast().id().equals(requestId)) {
            return false;
        }
        HumanRequest request = requests.getLast();
        // A failed pass may have recorded RUNNING before it threw. Its checkpoint can still resume.
        return board.state().filter(state -> state.status() == RunStatus.RUNNING
                || (state.status() == RunStatus.WAITING && request.waitingReason().equals(state.reason())
                        && request.step().equals(state.step()))).isPresent();
    }
}
