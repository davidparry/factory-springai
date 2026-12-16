package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * Turns an intake message into a start or an answer of the work's run. A start with no owner, and
 * no deployment owner, is refused before anything runs. A start that omits its risk tier uses
 * {@code low}. It does not choose the next step: the run does.
 */
public final class IntakePump {

    private final RunIntake intake;

    private final Runs runs;

    private final String deploymentOwner;

    /** Uses no deployment owner, so a start must name its own. */
    public IntakePump(RunIntake intake, Runs runs) {
        this(intake, runs, "");
    }

    /**
     * {@code deploymentOwner} is the person accountable for this deployment. A start that names no
     * owner uses it. When both are blank the start is refused.
     */
    public IntakePump(RunIntake intake, Runs runs, String deploymentOwner) {
        this.intake = Objects.requireNonNull(intake, "intake");
        this.runs = Objects.requireNonNull(runs, "runs");
        this.deploymentOwner = deploymentOwner == null ? "" : deploymentOwner.trim();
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

    public RunResult accept(IntakeMessage message) {
        Objects.requireNonNull(message, "message");
        if (message.kind() == IntakeMessage.Kind.ANSWER) {
            return this.runs.answer(message.work(), message.text());
        }
        String owner = message.owner() != null ? message.owner() : this.deploymentOwner;
        if (owner.isBlank()) {
            throw new UnownedStart();
        }
        List<ContextId> contexts = message.contexts().stream().map(ContextId::new).toList();
        RiskTier tier = message.riskTier() != null ? message.riskTier() : RiskTier.LOW;
        return this.runs.start(new RunRequest(message.work(), contexts, owner, tier, message.application()),
                message.text());
    }
}
