package com.davidparry.factory.hitl;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import com.davidparry.factory.adapter.human.ApprovalResumeCoordinator;

/** Discovers unanswered resume intents independently of HTTP traffic and intake. */
public final class ApprovalResumeWorker implements SmartLifecycle {

    private static final Logger LOG = LoggerFactory.getLogger(ApprovalResumeWorker.class);

    private final ApprovalResumeCoordinator coordinator;

    private ScheduledExecutorService poller;

    public ApprovalResumeWorker(ApprovalResumeCoordinator coordinator) {
        this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
    }

    @Override
    public synchronized void start() {
        if (this.poller == null) {
            this.poller = Executors.newSingleThreadScheduledExecutor(
                    Thread.ofPlatform().daemon().name("approval-resumes").factory());
            this.poller.scheduleWithFixedDelay(this::poll, 0, 1, TimeUnit.SECONDS);
        }
    }

    @Override
    public synchronized void stop() {
        if (this.poller != null) {
            this.poller.shutdownNow();
            this.poller = null;
        }
    }

    @Override
    public synchronized boolean isRunning() {
        return this.poller != null;
    }

    private void poll() {
        try {
            this.coordinator.retryPending();
        }
        catch (RuntimeException ex) {
            LOG.warn("Approval resume index could not be read", ex);
        }
    }
}
