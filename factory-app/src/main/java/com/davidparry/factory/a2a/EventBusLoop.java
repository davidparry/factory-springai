package com.davidparry.factory.a2a;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.a2aproject.sdk.server.events.MainEventBus;
import org.a2aproject.sdk.server.events.MainEventBusProcessor;
import org.a2aproject.sdk.server.events.QueueManager;
import org.a2aproject.sdk.server.tasks.PushNotificationSender;
import org.a2aproject.sdk.server.tasks.TaskStore;

/**
 * The A2A SDK's event bus processor, which saves each task event to the store and hands it to the
 * task's queues. It runs on a thread the server stops on close: the SDK's own start makes a thread
 * only CDI would stop. Push notifications are off, and the sender that would ignore them runs on the
 * loop's thread rather than the common pool.
 */
final class EventBusLoop extends MainEventBusProcessor implements AutoCloseable {

    private final ExecutorService thread = Executors
        .newSingleThreadExecutor(Thread.ofPlatform().name("a2a-event-bus").daemon().factory());

    EventBusLoop(MainEventBus bus, TaskStore tasks, QueueManager queues) {
        super(bus, tasks, PushNotificationSender.NOOP, queues);
        setPushNotificationExecutor(Runnable::run);
    }

    @Override
    public synchronized void start() {
        this.thread.execute(this);
    }

    @Override
    public void close() {
        this.thread.shutdownNow();
    }
}
