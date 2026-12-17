package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;

/**
 * Turns an intake message into a board write and one pass of the {@link RunDriver}. A start
 * appends requirements and an answer appends prior-qa from a human; blank text appends nothing but
 * the pass still runs. A start with no owner, and no deployment owner, is refused before that
 * write. A start that omits its risk tier uses {@code low}. It does not choose the next step. A
 * work id with the prefix of a link's index work, {@code human-link-}, of a delivery's,
 * {@code intake-seen-}, or of a work's lease board, {@code pass-lease-}, or the session directory's
 * or the memory jobs' own work, is refused before anything is written.
 * {@link #check} refuses a message the same way without accepting it, for an intake that queues it
 * first. A start that is accepted is recorded in the {@link SessionIndex}, with no client id, so
 * the session can be listed and opened by its work id.
 */
public final class IntakePump {

    private static final Producer INTAKE = Producer.source("run-intake");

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

    /** Handles up to {@code max} waiting messages. Returns how many were handled. */
    public int drain(int max) {
        int handled = 0;
        for (IntakeMessage message : this.intake.poll(max)) {
            accept(message);
            handled++;
        }
        return handled;
    }

    /**
     * Refuses {@code message} as {@link #accept} would before writing anything: a work id that is
     * reserved, or a start with no owner when the deployment names none.
     */
    public void check(IntakeMessage message) {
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
        if (PassLocks.reserved(message.work())) {
            throw new IllegalArgumentException("Work ids starting with " + PassLocks.PREFIX + " are reserved");
        }
        if (message.kind() == IntakeMessage.Kind.START && owner(message).isBlank()) {
            throw new UnownedStart();
        }
    }

    public RunResult accept(IntakeMessage message) {
        check(message);
        String owner = owner(message);
        if (!message.text().isBlank()) {
            MemoryId slice = message.kind() == IntakeMessage.Kind.START ? MemoryId.REQUIREMENTS : MemoryId.PRIOR_QA;
            Producer producer = message.kind() == IntakeMessage.Kind.START ? INTAKE : Producer.human();
            this.memory.append(message.work(), this.memory.head(message.work()), producer,
                    List.of(new NewEntry(slice, "String", message.text())));
        }
        List<ContextId> contexts = message.contexts().stream().map(ContextId::new).toList();
        RiskTier tier = message.riskTier();
        if (message.kind() == IntakeMessage.Kind.START && tier == null) {
            tier = RiskTier.LOW;
        }
        RunResult result = this.runs.run(new RunRequest(message.work(), contexts, owner, tier,
                message.application(), message.publishTo().stream().map(ContextId::new).toList()));
        if (message.kind() == IntakeMessage.Kind.START) {
            this.sessions.record(message.work());
        }
        return result;
    }

    private String owner(IntakeMessage message) {
        return message.owner() != null ? message.owner() : this.deploymentOwner;
    }
}
