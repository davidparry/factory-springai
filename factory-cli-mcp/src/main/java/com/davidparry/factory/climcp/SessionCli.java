package com.davidparry.factory.climcp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs one program with its working directory fixed to the session folder this process was given.
 * A path argument, including one reached through a symbolic link, has to stay inside that folder.
 * A shell is refused, because a shell string can name a path the argument check would not see as
 * a single path. Each output stream keeps its first {@link #MAX_OUTPUT_BYTES}; the rest is read and
 * dropped, so the program can finish, and the kept text ends with how much was dropped.
 *
 * <p>These checks read the arguments, not the program, so this is not a sandbox. A shell is known
 * by its name, and {@code env sh -c} runs one. Code passed to an interpreter, such as
 * {@code python3 -c}, is not read, and a path a program builds as it runs, such as from
 * {@code $HOME}, is not seen. A program has the access this process has, so it can rewrite a
 * checkout's requirements catalog without the spec server.
 */
public final class SessionCli {

    static final String OUTSIDE = "The path is outside the session directory.";

    /** The most of one output stream a command keeps. */
    static final int MAX_OUTPUT_BYTES = 1 << 20;

    private static final Set<String> SHELLS = Set.of("sh", "bash", "zsh", "dash", "csh", "ksh", "fish");

    private static final Pattern ABSOLUTE = Pattern.compile("(?:^|[\\s'\"=])(/[^\\s'\"]+)");

    private static final Pattern DOT_DOT = Pattern.compile("(^|[/\\\\])\\.\\.($|[/\\\\])");

    private final Path root;

    private final Duration timeout;

    private final Start start;

    /** A session directory and a start function, for a test of a failed or interrupted run. */
    SessionCli(Path root, Duration timeout, Start start) {
        Path absolute = root.toAbsolutePath().normalize();
        Path real = absolute;
        try {
            real = absolute.toRealPath();
        }
        catch (IOException ex) {
            real = absolute;
        }
        this.root = real;
        this.timeout = timeout;
        this.start = start;
    }

    /**
     * The session directory {@code envRoot} names. It is created when it is missing. A blank value
     * is refused.
     */
    public static SessionCli local(String envRoot) {
        if (envRoot == null || envRoot.isBlank()) {
            throw new IllegalArgumentException("CLI_MCP_ROOT is required.");
        }
        Path directory = Path.of(envRoot).toAbsolutePath().normalize();
        try {
            Files.createDirectories(directory);
            directory = directory.toRealPath();
        }
        catch (IOException ex) {
            throw new IllegalArgumentException("The session directory could not be created.");
        }
        return new SessionCli(directory, Duration.ofSeconds(120), ProcessBuilder::start);
    }

    /** The only directory this process may run a command in. */
    public Path root() {
        return this.root;
    }

    /** Runs {@code command} inside {@link #root()}. {@code arguments} may be null. */
    public String run(String command, List<String> arguments) {
        List<String> argv = command(command, arguments == null ? List.of() : arguments);
        Result result = execute(argv);
        if (result.exit() != 0) {
            String detail = result.error().isBlank() ? result.out() : result.error();
            return "Exit " + result.exit() + ".\n" + detail.strip();
        }
        return result.out();
    }

    private List<String> command(String command, List<String> arguments) {
        if (command == null || command.isBlank()) {
            throw new IllegalArgumentException("A command is required.");
        }
        if (command.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("A command is one program name.");
        }
        refuseShell(Path.of(command).getFileName().toString());
        if (command.indexOf('/') >= 0 || command.indexOf('\\') >= 0) {
            confine(command);
        }
        List<String> argv = new ArrayList<>();
        argv.add(command);
        for (String argument : arguments) {
            if (argument == null) {
                throw new IllegalArgumentException(OUTSIDE);
            }
            confine(argument);
            argv.add(argument);
        }
        return argv;
    }

    private static void refuseShell(String name) {
        if (SHELLS.contains(name)) {
            throw new IllegalArgumentException("A shell cannot run in the session directory.");
        }
    }

    private void confine(String argument) {
        if (DOT_DOT.matcher(argument).find()) {
            throw new IllegalArgumentException(OUTSIDE);
        }
        Matcher absolute = ABSOLUTE.matcher(argument);
        while (absolute.find()) {
            place(absolute.group(1));
        }
        int equals = argument.indexOf('=');
        if (equals >= 0) {
            String candidate = argument.substring(equals + 1);
            if (candidate.isEmpty()) {
                return;
            }
            place(candidate);
            return;
        }
        place(argument);
    }

    private void place(String text) {
        Path path;
        try {
            path = Path.of(text);
        }
        catch (InvalidPathException ex) {
            throw new IllegalArgumentException(OUTSIDE);
        }
        Path resolved = (path.isAbsolute() ? path : this.root.resolve(path)).normalize();
        Path real = realTarget(resolved);
        if (!real.startsWith(this.root)) {
            throw new IllegalArgumentException(OUTSIDE);
        }
    }

    private Path realTarget(Path resolved) {
        Path cursor = resolved;
        while (!cursor.equals(this.root) && !Files.exists(cursor)) {
            cursor = cursor.getParent();
        }
        try {
            Path realBase = cursor.toRealPath();
            Path rest = cursor.equals(resolved) ? Path.of("") : cursor.relativize(resolved);
            return rest.toString().isEmpty() ? realBase : realBase.resolve(rest).normalize();
        }
        catch (IOException ex) {
            throw new IllegalArgumentException(OUTSIDE);
        }
    }

    private Result execute(List<String> argv) {
        ProcessBuilder builder = new ProcessBuilder(argv);
        builder.directory(this.root.toFile());
        builder.redirectErrorStream(false);
        Process process;
        try {
            process = this.start.start(builder);
        }
        catch (IOException ex) {
            throw new IllegalArgumentException(argv.get(0) + " could not be run.");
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
            throw new IllegalArgumentException(argv.get(0) + " could not be read.");
        }
        return new Result(process.exitValue(), output.get(), error.get());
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

    record Result(int exit, String out, String error) {
    }
}
