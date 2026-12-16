package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs {@code git} and {@code ssh} as the local user. An anonymous command turns credential helpers
 * off and does not prompt, so a public read cannot use a stored password. A command that is not
 * anonymous keeps the user's environment, including the SSH config. Each output stream keeps its
 * first {@link #MAX_OUTPUT_BYTES}; the rest is read and dropped, so the command can finish, and the
 * kept text ends with how much was dropped.
 */
public final class ProcessCommands implements GitWorkspace.Commands {

    /** The most of one output stream a command keeps. */
    static final int MAX_OUTPUT_BYTES = 1 << 20;

    private final Duration timeout;

    private final Start start;

    public ProcessCommands() {
        this(Duration.ofSeconds(120));
    }

    ProcessCommands(Duration timeout) {
        this(timeout, ProcessBuilder::start);
    }

    /** {@code start} replaces {@link ProcessBuilder#start()} in tests of a failed or interrupted read. */
    ProcessCommands(Duration timeout, Start start) {
        this.timeout = timeout;
        this.start = start;
    }

    @Override
    public GitWorkspace.CommandResult run(List<String> command, boolean anonymous) {
        ProcessBuilder builder = new ProcessBuilder(command);
        if (anonymous) {
            Map<String, String> env = builder.environment();
            env.put("GIT_TERMINAL_PROMPT", "0");
            env.put("GIT_CONFIG_NOSYSTEM", "1");
            env.put("GIT_CONFIG_GLOBAL", "/dev/null");
            env.put("GIT_CONFIG_SYSTEM", "/dev/null");
            env.remove("GIT_ASKPASS");
            env.remove("SSH_ASKPASS");
        }
        builder.redirectErrorStream(false);
        Process process;
        try {
            process = this.start.start(builder);
        }
        catch (IOException ex) {
            throw new IllegalArgumentException(command.get(0) + " could not be run.");
        }
        AtomicReference<String> output = new AtomicReference<>("");
        AtomicReference<String> error = new AtomicReference<>("");
        AtomicReference<IOException> failure = new AtomicReference<>();
        Thread out = Thread.ofVirtual().start(() -> readInto(process.getInputStream(), output, failure));
        Thread err = Thread.ofVirtual().start(() -> readInto(process.getErrorStream(), error, failure));
        try {
            boolean finished = process.waitFor(this.timeout.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                out.join();
                err.join();
                throw new IllegalArgumentException("The command timed out.");
            }
            out.join();
            err.join();
        }
        catch (InterruptedException ex) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IllegalArgumentException("The command was interrupted.");
        }
        if (failure.get() != null) {
            throw new IllegalArgumentException(command.get(0) + " could not be read.");
        }
        return new GitWorkspace.CommandResult(process.exitValue(), output.get(), error.get());
    }

    static void readInto(InputStream stream, AtomicReference<String> into, AtomicReference<IOException> failure) {
        try {
            String kept = new String(stream.readNBytes(MAX_OUTPUT_BYTES), StandardCharsets.UTF_8);
            long dropped = stream.transferTo(OutputStream.nullOutputStream());
            into.set(dropped == 0 ? kept
                    : kept + "\n[Output cut to %d bytes; %d more were dropped.]".formatted(MAX_OUTPUT_BYTES, dropped));
        }
        catch (IOException ex) {
            failure.set(ex);
        }
    }

    /** Starts the process a command built. */
    @FunctionalInterface
    interface Start {

        Process start(ProcessBuilder builder) throws IOException;
    }
}
