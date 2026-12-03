package com.davidparry.factory.adapter.pass;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.Blackboard;
import com.embabel.agent.core.EarlyTermination;
import com.embabel.agent.core.EarlyTerminationPolicy;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.KillSwitch;

/**
 * The two limits a run's budget does not hold: the kill switch, and the run's deadline, wall time from
 * its start less the time it waited for people's decisions. Each is an Embabel early-termination
 * policy, and each step checks them again before it runs, because a process restored from its
 * snapshot keeps only its budget's policies.
 */
public final class PassLimits {

    private final KillSwitch killSwitch;

    private final Clock clock;

    private final Duration maxDuration;

    public PassLimits(KillSwitch killSwitch, Clock clock, Duration maxDuration) {
        this.killSwitch = Objects.requireNonNull(killSwitch, "killSwitch");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.maxDuration = Objects.requireNonNull(maxDuration, "maxDuration");
    }

    /** The reason the run on {@code blackboard} must stop before its next step; empty when it may go on. */
    public Optional<ReasonCode> reached(Blackboard blackboard) {
        if (this.killSwitch.engaged()) {
            return Optional.of(ReasonCode.KILL_SWITCH);
        }
        RunStart start = blackboard.last(RunStart.class);
        if (start != null && this.clock.millis() - start.startedAtMillis() - waitedMillis(blackboard) >= this.maxDuration
                .toMillis()) {
            return Optional.of(ReasonCode.RUN_DEADLINE);
        }
        return Optional.empty();
    }

    /** The stage a run that must stop goes to; empty when it may go on. */
    Optional<Stage> stopped(Blackboard blackboard) {
        return reached(blackboard).map(reason -> new Stage.Stopped(reason.code()));
    }

    /** The kill switch and the deadline as policies, which Embabel checks before each action. */
    public List<EarlyTerminationPolicy> policies() {
        return List.of(new Limit(ReasonCode.KILL_SWITCH, this), new Limit(ReasonCode.RUN_DEADLINE, this));
    }

    /** Time the run spent waiting for people's decisions. */
    long waitedMillis(Blackboard blackboard) {
        Map<String, HumanDecision> decisions = blackboard.objectsOfType(HumanDecision.class).stream()
                .collect(Collectors.toMap(HumanDecision::request, Function.identity(), (first, second) -> first));
        long now = this.clock.millis();
        long waited = 0;
        for (HumanRequest request : blackboard.objectsOfType(HumanRequest.class)) {
            HumanDecision decision = decisions.get(request.id());
            long ended = decision != null ? decision.decidedAtMillis() : Math.min(now, request.expiresAtMillis());
            waited += Math.max(0, ended - request.openedAtMillis());
        }
        return waited;
    }

    /** One of the limits, named by its reason code so a terminated run reports it. */
    record Limit(ReasonCode reason, PassLimits limits) implements EarlyTerminationPolicy {

        @Override
        public String getName() {
            return this.reason.code();
        }

        @Override
        public EarlyTermination shouldTerminate(AgentProcess process) {
            return this.limits.reached(process).filter(this.reason::equals)
                    .map(hit -> new EarlyTermination(process, false, hit.code(), this))
                    .orElse(null);
        }
    }
}
