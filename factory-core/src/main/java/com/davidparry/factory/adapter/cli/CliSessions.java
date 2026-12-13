package com.davidparry.factory.adapter.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * One command server per server session. The directory is {@code <sandbox>/<session id>}, the same
 * folder the session's checkouts use as their parent. The session id has to be one path segment,
 * so a command cannot be aimed at another session's folder.
 */
public final class CliSessions {

    static final String SEGMENT = "The session id has to be one path segment.";

    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._-]+");

    private static final Path DEFAULT_SANDBOX = Path.of("target/agent-sandbox");

    private final Path sandbox;

    private final Opener opener;

    private final ConcurrentHashMap<WorkId, SessionCommand> sessions = new ConcurrentHashMap<>();

    public CliSessions(Path sandbox, Opener opener) {
        this.sandbox = (sandbox == null ? DEFAULT_SANDBOX : sandbox).toAbsolutePath().normalize();
        this.opener = opener;
    }

    /**
     * A session map whose opener starts the command server when {@code command} and {@code jar} are
     * both set. Otherwise a command answers that the server is not configured and nothing is started.
     */
    public static CliSessions start(String sandbox, String command, String jar) {
        Path root = sandbox == null || sandbox.isBlank() ? null : Path.of(sandbox);
        Opener opener = configured(command, jar) ? new StdioCliClient(command, jar)::open
                : directory -> (cmd, args) -> "The session command server is not configured.";
        return new CliSessions(root, opener);
    }

    static boolean configured(String command, String jar) {
        return command != null && !command.isBlank() && jar != null && !jar.isBlank();
    }

    /** The session folder, created when it is missing. */
    public Path directory(WorkId work) {
        String segment = work.value();
        if (segment.equals(".") || segment.equals("..") || !SAFE.matcher(segment).matches()) {
            throw new IllegalArgumentException(SEGMENT);
        }
        Path directory = this.sandbox.resolve(segment).normalize();
        try {
            Files.createDirectories(directory);
        }
        catch (IOException ex) {
            throw new IllegalArgumentException("The session directory could not be created.");
        }
        return directory;
    }

    /** Runs {@code command} in the folder for {@code work}, starting that session's server once. */
    public String run(WorkId work, String command, List<String> arguments) {
        SessionCommand session = this.sessions.computeIfAbsent(work, id -> this.opener.open(directory(id)));
        return session.run(command, arguments);
    }

    Path sandbox() {
        return this.sandbox;
    }

    /** Starts the command server for one session directory. */
    @FunctionalInterface
    public interface Opener {

        SessionCommand open(Path directory);
    }
}
