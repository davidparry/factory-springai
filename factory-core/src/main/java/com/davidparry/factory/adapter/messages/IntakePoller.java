package com.davidparry.factory.adapter.messages;

import java.time.Duration;
import java.util.Objects;
import java.util.function.IntUnaryOperator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.run.IntakePump;

/**
 * Drains an intake source on one daemon thread until the context stops. An empty drain waits
 * 200 ms before the next, and a failed one is logged and waits 500 ms.
 */
public final class IntakePoller implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(IntakePoller.class);

    private final String name;

    private final IntUnaryOperator drain;

    private final Sleeper sleeper;

    private volatile boolean running;

    private Thread thread;

    public IntakePoller(IntakePump pump, Sleeper sleeper) {
        this("run-intake", Objects.requireNonNull(pump, "pump")::drain, sleeper);
    }

    public IntakePoller(String name, IntUnaryOperator drain, Sleeper sleeper) {
        this.name = Objects.requireNonNull(name, "name");
        this.drain = Objects.requireNonNull(drain, "drain");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper");
    }

    @Override
    public void start() {
        this.running = true;
        this.thread = new Thread(this::loop, this.name);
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
                if (this.drain.applyAsInt(10) == 0) {
                    this.sleeper.sleep(Duration.ofMillis(200));
                }
            }
            catch (RuntimeException ex) {
                if (!this.running) {
                    return;
                }
                log.warn("{} poll failed ({})", this.name, ex.toString());
                this.sleeper.sleep(Duration.ofMillis(500));
            }
        }
    }
}
