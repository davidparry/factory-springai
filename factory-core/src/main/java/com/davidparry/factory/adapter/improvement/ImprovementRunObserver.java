package com.davidparry.factory.adapter.improvement;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Opens an improvement pass around one factory pass and leaves it pending when the pass stops.
 * It does not run the improvement workflow. A pass that recorded nothing, such as a run that was already
 * finished, is discarded. A wake-up that fails still leaves the row pending.
 */
public final class ImprovementRunObserver implements RunObserver {

    private static final Logger log = LoggerFactory.getLogger(ImprovementRunObserver.class);

    private final ImprovementStore store;

    private final ImprovementSignal signal;

    private final MeterRegistry meters;

    public ImprovementRunObserver(ImprovementStore store, ImprovementSignal signal, MeterRegistry meters) {
        this.store = Objects.requireNonNull(store, "store");
        this.signal = Objects.requireNonNull(signal, "signal");
        this.meters = meters;
    }

    @Override
    public RunResult observeRun(WorkId work, Supplier<RunResult> pass) {
        UUID id = this.store.open(work, java.time.Instant.now());
        if (id == null) {
            return pass.get();
        }
        Replay.open(id);
        try {
            RunResult result = pass.get();
            pending(id, result.status(), metrics(result));
            return result;
        }
        catch (RuntimeException ex) {
            pending(id, RunStatus.FAILED, ex.getClass().getSimpleName());
            throw ex;
        }
        finally {
            Replay.close();
        }
    }

    private void pending(UUID id, RunStatus status, String metrics) {
        try {
            if (this.store.turns(id).isEmpty()) {
                this.store.discard(id);
                return;
            }
            Replay.metrics(metrics);
            this.store.finish(id, status, metrics);
            wake();
        }
        catch (RuntimeException ex) {
            log.warn("improvement pass {} could not be stored ({})", id, ex.getClass().getName());
        }
    }

    private void wake() {
        try {
            this.signal.wake();
        }
        catch (RuntimeException ex) {
            log.warn("improvement wake failed ({})", ex.getClass().getName());
        }
    }

    private String metrics(RunResult result) {
        StringBuilder out = new StringBuilder();
        out.append("status: ").append(result.status().code()).append('\n');
        out.append("reason: ").append(result.reason()).append('\n');
        if (result.state().step() != null) {
            out.append("step: ").append(result.state().step()).append('\n');
        }
        out.append("steps: ").append(result.stepsRun()).append('\n');
        out.append("tokens: ").append(result.state().tokensSpent()).append('\n');
        if (this.meters != null) {
            for (Meter meter : this.meters.getMeters()) {
                if (meter.getId().getName().startsWith("app.ai.")) {
                    out.append(meter.getId().getName()).append('\n');
                }
            }
        }
        return out.toString();
    }
}
