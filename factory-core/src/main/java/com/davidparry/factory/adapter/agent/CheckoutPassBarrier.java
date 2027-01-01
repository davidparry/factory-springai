package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Serializes a checkout operation with publication of the next pass's owner. Processes sharing
 * checkout files must also share this sandbox directory and its filesystem locking semantics.
 * The lock files are stable; never remove one to release its lock. The OS releases locks on exit.
 */
public final class CheckoutPassBarrier {

    private static final Map<Path, Local> LOCALS = new ConcurrentHashMap<>();

    private CheckoutPassBarrier() {
    }

    public static <T> T within(Path sandbox, WorkId work, Supplier<T> action) {
        try {
            Path locks = Files.createDirectories(Files.createDirectories(sandbox).resolve(".factory-pass-locks"))
                    .toRealPath();
            Path file = locks.resolve(TextDigest.sha256(work.value()) + ".lock");
            Local local = LOCALS.compute(file, (path, current) -> (current == null ? new Local() : current).use());
            try {
                local.lock.lockInterruptibly();
                try {
                    if (local.lock.getHoldCount() > 1) {
                        return action.get();
                    }
                    try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE,
                            StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
                            FileLock ignored = channel.lock()) {
                        return action.get();
                    }
                }
                finally {
                    local.lock.unlock();
                }
            }
            finally {
                LOCALS.compute(file, (path, current) -> --current.users == 0 ? null : current);
            }
        }
        catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting for the checkout of " + work, interrupted);
        }
        catch (IOException failure) {
            throw new IllegalStateException("Could not lock the checkout of " + work, failure);
        }
    }

    private static final class Local {

        private final ReentrantLock lock = new ReentrantLock();

        private int users;

        Local use() {
            this.users++;
            return this;
        }
    }
}
