package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;

/**
 * Turns an intake message into a board write and one pass of the {@link RunDriver}. A start
 * appends requirements and an answer appends prior-qa from a human; blank text adds no run input
 * but the pass still runs. A start with no owner, and no deployment owner, is refused before that
 * write. A start that omits its risk tier uses {@code low}. It does not choose the next step. A
 * work id with the prefix of a link's index work, {@code human-link-}, of a delivery's,
 * {@code intake-seen-}, or of a work's lease board, {@code pass-lease-}, or the session directory's
 * or the memory jobs' or HTTP inbox's own work, is refused before anything is written.
 * {@link #check} refuses a message the same way without accepting it, for an intake that queues it
 * first. A start that is accepted is recorded in the {@link SessionIndex}, with no client id, so
 * the session can be listed and opened by its work id.
 */
public final class IntakePump {

    private static final Producer INTAKE = Producer.source("run-intake");

    static final MemoryId APPLIED = new MemoryId("intake-applied");

    private final RunIntake intake;

    private final MemoryStore memory;

    private final RunDriver runs;

    private final String deploymentOwner;

    private final SessionIndex sessions;

    /** Uses no deployment owner, so a start must name its own. */
    public IntakePump(RunIntake intake, MemoryStore memory, RunDriver runs) {
        this(intake, memory, runs, "");
    }

    /**
     * {@code deploymentOwner} is the person accountable for this deployment. A start that names no
     * owner uses it. When both are blank the start is refused and nothing is written.
     */
    public IntakePump(RunIntake intake, MemoryStore memory, RunDriver runs, String deploymentOwner) {
        this.intake = Objects.requireNonNull(intake, "intake");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.runs = Objects.requireNonNull(runs, "runs");
        this.deploymentOwner = deploymentOwner == null ? "" : deploymentOwner.trim();
        this.sessions = new SessionIndex(memory);
    }

    /**
     * Handles up to {@code max} waiting messages. A failure is reported after trying the tail:
     * the broker has already handed out this batch and will not return it again.
     */
    public int drain(int max) {
        int handled = 0;
        RuntimeException firstFailure = null;
        for (IntakeMessage message : this.intake.poll(max)) {
            try {
                accept(message);
                handled++;
            }
            catch (RuntimeException failed) {
                if (firstFailure == null) {
                    firstFailure = failed;
                }
            }
        }
        if (firstFailure != null) {
            throw firstFailure;
        }
        return handled;
    }

    /** Refuses invalid messages as {@link #accept} would before writing anything. */
    public void check(IntakeMessage message) {
        request(message, owner(message));
    }

    private static void checkWork(IntakeMessage message, String owner) {
        Objects.requireNonNull(message, "message");
        if (HumanLinks.reserved(message.work())) {
            throw new IllegalArgumentException("Work ids starting with " + HumanLinks.PREFIX + " are reserved");
        }
        if (SeenDeliveries.reserved(message.work())) {
            throw new IllegalArgumentException("Work ids starting with " + SeenDeliveries.PREFIX + " are reserved");
        }
        if (SessionIndex.reserved(message.work())) {
            throw new IllegalArgumentException("The work id factory-sessions is reserved");
        }
        if (BoardMemoryJobs.reserved(message.work())) {
            throw new IllegalArgumentException("The work id " + BoardMemoryJobs.WORK.value() + " is reserved");
        }
        if (IntakeInbox.WORK.equals(message.work())) {
            throw new IllegalArgumentException("The work id " + IntakeInbox.WORK.value() + " is reserved");
        }
        if (PassLocks.reserved(message.work())) {
            throw new IllegalArgumentException("Work ids starting with " + PassLocks.PREFIX + " are reserved");
        }
        if (message.kind() == IntakeMessage.Kind.START && owner.isBlank()) {
            throw new UnownedStart();
        }
    }

    /** Fixes the effective owner at acceptance so recovery does not depend on deployment defaults. */
    IntakeMessage forInbox(IntakeMessage message) {
        check(message);
        if (message.owner() != null || this.deploymentOwner.isBlank()) {
            return message;
        }
        return new IntakeMessage(message.work(), message.kind(), message.text(), message.contexts(),
                this.deploymentOwner, message.riskTier(), message.application(), message.publishTo());
    }

    public RunResult accept(IntakeMessage message) {
        RunRequest request = request(message, owner(message));
        List<NewEntry> input = input(message);
        if (!input.isEmpty()) {
            this.memory.append(message.work(), this.memory.head(message.work()), producer(message), input);
        }
        return run(message, request);
    }

    /** Applies a pending message with its inbox sequence as the stable delivery id. */
    RunResult acceptPending(IntakeMessage message, long sequence) {
        RunRequest request = request(message, message.owner() == null ? "" : message.owner());
        appendOnce(message, Long.toString(sequence));
        return run(message, request);
    }

    private void appendOnce(IntakeMessage message, String delivery) {
        List<NewEntry> entries = new ArrayList<>(input(message));
        entries.add(new NewEntry(APPLIED, "String", delivery));
        MemoryConflictException last = null;
        for (int tries = 0; tries < RunBoard.APPEND_TRIES; tries++) {
            long head = this.memory.head(message.work());
            if (this.memory.visible(message.work(), APPLIED).stream()
                    .anyMatch(entry -> entry.payload().equals(delivery))) {
                return;
            }
            try {
                BoardFence.append(this.memory, message.work(), head, producer(message), entries);
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    private static List<NewEntry> input(IntakeMessage message) {
        if (message.text().isBlank()) {
            return List.of();
        }
        MemoryId slice = message.kind() == IntakeMessage.Kind.START ? MemoryId.REQUIREMENTS : MemoryId.PRIOR_QA;
        return List.of(new NewEntry(slice, "String", message.text()));
    }

    private static Producer producer(IntakeMessage message) {
        return message.kind() == IntakeMessage.Kind.START ? INTAKE : Producer.human();
    }

    private static RunRequest request(IntakeMessage message, String owner) {
        checkWork(message, owner);
        List<ContextId> contexts = message.contexts().stream().map(ContextId::new).toList();
        RiskTier tier = message.riskTier();
        if (message.kind() == IntakeMessage.Kind.START && tier == null) {
            tier = RiskTier.LOW;
        }
        return new RunRequest(message.work(), contexts, owner, tier,
                message.application(), message.publishTo().stream().map(ContextId::new).toList());
    }

    private RunResult run(IntakeMessage message, RunRequest request) {
        RunResult result = this.runs.run(request);
        if (message.kind() == IntakeMessage.Kind.START) {
            this.sessions.record(message.work());
        }
        return result;
    }

    private String owner(IntakeMessage message) {
        Objects.requireNonNull(message, "message");
        return message.owner() != null ? message.owner() : this.deploymentOwner;
    }
}
