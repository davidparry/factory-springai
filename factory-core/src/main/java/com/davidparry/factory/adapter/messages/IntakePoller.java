package com.davidparry.factory.adapter.messages;

import java.time.Duration;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.run.IntakePump;

/**
 * Keeps the intake pump draining the run intake, at most 10 messages at a time, on one daemon
 * thread until the context stops. An empty drain waits 200 ms before the next, and a failed one is
 * logged and waits 500 ms.
 */
public final class IntakePoller implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(IntakePoller.class);

    private final IntakePump pump;

    private final Sleeper sleeper;

    private volatile boolean running;

    private Thread thread;

    public IntakePoller(IntakePump pump, Sleeper sleeper) {
        this.pump = Objects.requireNonNull(pump, "pump");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper");
    }

    @Override
    public void start() {
        this.running = true;
        this.thread = new Thread(this::loop, "run-intake");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    @Override
    public void stop() {
        this.running = false;
        if (this.thread != null) {
            this.thread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }

    private void loop() {
        while (this.running) {
            try {
                if (this.pump.drain(10) == 0) {
                    this.sleeper.sleep(Duration.ofMillis(200));
                }
            }
            catch (RuntimeException ex) {
                if (!this.running) {
                    return;
                }
                log.warn("intake poll failed ({})", ex.toString());
                this.sleeper.sleep(Duration.ofMillis(500));
            }
        }
    }
}
