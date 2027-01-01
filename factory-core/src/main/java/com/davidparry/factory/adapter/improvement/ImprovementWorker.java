package com.davidparry.factory.adapter.improvement;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.PublishResult;
import com.davidparry.factory.domain.improvement.ReplayTurn;

/**
 * Runs the improvement workflow on one daemon thread, off the factory run. The thread polls even
 * when a wake-up is lost, and a crash leaves the row to be leased again once its lease ends.
 */
public final class ImprovementWorker implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(ImprovementWorker.class);

    /** How long one worker holds a pass before another may take it. */
    public static final Duration LEASE = Duration.ofMinutes(5);

    /** How long an idle worker waits before looking for a pending pass again. */
    public static final Duration POLL = Duration.ofSeconds(1);

    /** Stored when review still rejects the draft after one redraft. */
    static final String REVIEW_REJECTED = "review rejected the draft";

    static final String CHANGE_REFUSED = "the draft is outside the publication allowlist";

    private final ImprovementStore store;

    private final ImprovementWorkflow workflow;

    private final ChangePublisher publisher;

    private final LocalChanges local;

    private final ImprovementSignal signal;

    private final Clock clock;

    private final Duration retention;

    private final boolean enabled;

    private volatile boolean running;

    private Thread thread;

    public ImprovementWorker(ImprovementStore store, ImprovementWorkflow workflow, ChangePublisher publisher,
            LocalChanges local, ImprovementSignal signal, Clock clock, Duration retention) {
        this(store, workflow, publisher, local, signal, clock, retention, true);
    }

    public ImprovementWorker(ImprovementStore store, ImprovementWorkflow workflow, ChangePublisher publisher,
            LocalChanges local, ImprovementSignal signal, Clock clock, Duration retention, boolean enabled) {
        this.store = Objects.requireNonNull(store, "store");
        this.workflow = Objects.requireNonNull(workflow, "workflow");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.local = Objects.requireNonNull(local, "local");
        this.signal = Objects.requireNonNull(signal, "signal");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.retention = Objects.requireNonNull(retention, "retention");
        this.enabled = enabled;
    }

    /**
     * Judges one pending pass, or none when nothing is waiting. Returns how many passes were
     * judged.
     */
    public int judgeOne(Instant now) {
        this.store.sweep(now.minus(this.retention));
        Optional<LeasedPass> leased = this.store.lease(now, LEASE);
        if (leased.isEmpty()) {
            return 0;
        }
        LeasedPass pass = leased.get();
        try {
            judge(pass);
            this.store.markJudged(pass.id());
            return 1;
        }
        catch (RuntimeException ex) {
            this.store.release(pass.id());
            throw ex;
        }
    }

    private void judge(LeasedPass pass) {
        List<ReplayTurn> turns = this.store.turns(pass.id());
        if (turns.isEmpty()) {
            return;
        }
        ImprovementWorkflow.Decision decision = this.workflow.decide(pass, turns);
        Judgment judged = decision.judgment();
        String pull = null;
        String note = null;
        String branch = null;
        String diff = null;
        if (!decision.accepted()) {
            note = REVIEW_REJECTED;
            judged = new Judgment(judged.agent(), judged.verdict(), ChangeKind.INSTRUCTION, judged.suggestion(),
                    judged.edits(), null);
            diff = this.local.preview(judged.edits());
        }
        else if (judged.changeKind().publishable() && !GitHubChangePublisher.allowed(judged)) {
            note = CHANGE_REFUSED;
            judged = new Judgment(judged.agent(), judged.verdict(), ChangeKind.INSTRUCTION, judged.suggestion(),
                    judged.edits(), null);
        }
        else if (judged.changeKind().publishable()) {
            LocalChanges.Prepared prepared = this.local.prepare(pass.work().value(), judged.agent(), judged.edits());
            branch = prepared.branch();
            diff = prepared.diff() != null ? prepared.diff() : this.local.preview(judged.edits());
            PublishResult published = publish(pass, judged);
            pull = published.url();
            note = combine(published.note(), prepared.note());
        }
        else if (!judged.edits().isEmpty()) {
            diff = this.local.preview(judged.edits());
        }
        this.store.saveJudgment(pass.id(), judged.withPublish(pull, note).withLocal(branch, diff));
    }

    /** Both notes arrive blank-free: {@link PublishResult} and {@link LocalChanges.Prepared} drop blank text. */
    private static String combine(String remote, String local) {
        if (remote == null) {
            return local;
        }
        if (local == null) {
            return remote;
        }
        return remote + " " + local;
    }

    private PublishResult publish(LeasedPass pass, Judgment judged) {
        try {
            return this.publisher.open(pass.work().value(), judged);
        }
        catch (RuntimeException ex) {
            log.warn("improvement pull request for pass {} was not opened ({})", pass.id(), ex.getClass().getName());
            return PublishResult.skipped("the pull request was not opened: " + ex.getClass().getSimpleName());
        }
    }

    @Override
    public void start() {
        if (!this.enabled) {
            return;
        }
        this.running = true;
        this.thread = new Thread(this::loop, "improvement");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    @Override
    public void stop() {
        this.running = false;
        if (this.thread != null) {
            this.thread.interrupt();
        }
        this.signal.wake();
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }

    /** Tests that share a scripted model leave the thread off and call {@link #judgeOne} themselves. */
    @Override
    public boolean isAutoStartup() {
        return this.enabled;
    }

    /** Only {@link #stop} interrupts this thread, and it clears {@code running} first. */
    private void loop() {
        while (this.running) {
            try {
                if (judgeOne(this.clock.instant()) == 0) {
                    this.signal.await(POLL);
                }
            }
            catch (RuntimeException ex) {
                if (!this.running) {
                    return;
                }
                log.warn("improvement pass failed ({})", ex.getClass().getName());
                this.signal.await(POLL);
            }
        }
    }

    /**
     * Opens a pull request for a pack, code, or configuration judgment that review accepted, or
     * explains why it did not. Nothing is merged.
     */
    public interface ChangePublisher {

        /** The pull request url, or a note when the judgment stays stored without one. */
        PublishResult open(String work, Judgment judgment);
    }
}
