package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs {@code git} and {@code ssh} as the local user. An anonymous command turns credential helpers
 * off and does not prompt, so a public read cannot use a stored password. A command that is not
 * anonymous keeps the user's environment, including the SSH config.
 */
public final class ProcessCommands implements GitWorkspace.Commands {

    private final Duration timeout;

    public ProcessCommands() {
        this(Duration.ofSeconds(120));
    }

    ProcessCommands(Duration timeout) {
        this.timeout = timeout;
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
            process = builder.start();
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

    private static void readInto(InputStream stream, AtomicReference<String> into, AtomicReference<IOException> failure) {
        try {
            into.set(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
        catch (IOException ex) {
            failure.set(ex);
        }
    }
}
