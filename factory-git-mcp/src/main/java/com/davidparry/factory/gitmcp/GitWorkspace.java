package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Checks a public https repository out under a workspace directory and can change files there.
 * Commit runs only after {@code ssh} in batch mode can already log in to that host. The server
 * never stores a password and never pushes.
 */
public final class GitWorkspace {

    private static final Logger log = LoggerFactory.getLogger(GitWorkspace.class);

    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._-]+");

    private final Path root;

    private final Commands commands;

    private final Pages pages;

    public GitWorkspace(Path root, Commands commands, Pages pages) {
        this.root = Objects.requireNonNull(root, "root").toAbsolutePath().normalize();
        this.commands = Objects.requireNonNull(commands, "commands");
        this.pages = Objects.requireNonNull(pages, "pages");
    }

    /**
     * The workspace for this process. {@code envRoot} is {@code GIT_MCP_ROOT}. When it is blank, the
     * directory is {@code home/.factory/git-mcp}.
     */
    public static GitWorkspace local(String envRoot, String home) {
        Path directory = envRoot == null || envRoot.isBlank() ? Path.of(home, ".factory", "git-mcp") : Path.of(envRoot);
        return new GitWorkspace(directory, new ProcessCommands(), GitHubPages.network());
    }

    /** The directory checkouts live under. */
    public Path root() {
        return this.root;
    }

    /** Checks {@code url} out, or reuses the checkout when it is already that remote. */
    public String cloneRepository(String url) {
        return cloneRepository(url, null);
    }

    /**
     * Checks {@code url} out under {@code session} when that is one path segment, or under the
     * owner and name when {@code session} is blank. A checkout that is already that remote is
     * reused.
     */
    public String cloneRepository(String url, String session) {
        Repository repository = repository(url);
        requirePublic(repository);
        Path directory = directory(repository, session(session));
        if (Files.isDirectory(directory)) {
            String origin = origin(directory);
            if (origin == null || !canonical(origin).equals(canonical(repository.url()))) {
                throw new IllegalArgumentException("The checkout already belongs to a different repository.");
            }
            log.info("Reusing checkout of {}", repository.url());
            return "Already checked out at " + directory + ".";
        }
        boolean created = !Files.exists(directory);
        try {
            Files.createDirectories(directory.getParent());
        }
        catch (IOException ex) {
            throw new IllegalArgumentException("The checkout directory could not be created.");
        }
        CommandResult cloned = gitAnonymous("clone", "--depth", "1", "--", repository.url(), directory.toString());
        if (cloned.exit() != 0) {
            if (created) {
                delete(directory);
            }
            log.info("Refused to check out {}", repository.url());
            throw new IllegalArgumentException("The repository could not be read without logging in.");
        }
        log.info("Checked out {}", repository.url());
        return "Checked out " + repository.url() + " at " + directory + ".";
    }

    /** The branch and porcelain status of the checkout for {@code url}. */
    public String status(String url) {
        return status(url, null);
    }

    /** The branch and porcelain status of the checkout for {@code url} under {@code session}. */
    public String status(String url, String session) {
        Path directory = checkedOut(url, session);
        CommandResult status = git("-C", directory.toString(), "status", "--porcelain=v1", "-b");
        if (status.exit() != 0) {
            throw new IllegalArgumentException("The checkout status could not be read.");
        }
        return status.out().strip();
    }

    /** Writes {@code contents} at {@code path} inside the checkout. Does not commit. */
    public String writeFile(String url, String path, String contents) {
        return writeFile(url, null, path, contents);
    }

    /** Writes {@code contents} at {@code path} inside the checkout under {@code session}. Does not commit. */
    public String writeFile(String url, String session, String path, String contents) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("A file path is required.");
        }
        if (contents == null) {
            throw new IllegalArgumentException("The file contents are required.");
        }
        Path directory = checkedOut(url, session);
        Path relative = Path.of(path);
        if (relative.isAbsolute()) {
            throw new IllegalArgumentException("The path is outside the checkout.");
        }
        for (Path part : relative) {
            if (part.toString().equals(".git")) {
                throw new IllegalArgumentException("The path cannot change git metadata.");
            }
        }
        Path file = directory.resolve(relative).normalize();
        if (!file.startsWith(directory)) {
            throw new IllegalArgumentException("The path is outside the checkout.");
        }
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, contents);
        }
        catch (IOException ex) {
            throw new IllegalArgumentException("The file could not be written.");
        }
        log.info("Wrote {} in the checkout of {}", path, repository(url).url());
        return "Wrote " + path + " in " + directory + ".";
    }

    /**
     * Commits the checkout when batch-mode SSH to its host already succeeds. The author is the
     * user's {@code user.name} and {@code user.email}. Nothing is pushed.
     */
    public String commit(String url, String message) {
        return commit(url, null, message);
    }

    /** Commits the checkout under {@code session}. Nothing is pushed. */
    public String commit(String url, String session, String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("A commit message is required.");
        }
        Repository repository = repository(url);
        Path directory = checkedOut(url, session);
        requireSsh(repository);
        requireIdentity();
        CommandResult added = git("-C", directory.toString(), "add", "-A");
        if (added.exit() != 0) {
            throw new IllegalArgumentException("The checkout could not be staged.");
        }
        CommandResult committed = git("-C", directory.toString(), "commit", "-m", message);
        if (committed.exit() != 0) {
            if (committed.text().contains("nothing to commit")) {
                throw new IllegalArgumentException("There is nothing to commit.");
            }
            throw new IllegalArgumentException("The checkout could not be committed.");
        }
        log.info("Committed the checkout of {}", repository.url());
        return "Committed in " + directory + ".";
    }

    private void requirePublic(Repository repository) {
        if ("github.com".equals(repository.host())) {
            String body;
            try {
                body = this.pages.body(URI.create(
                        "https://api.github.com/repos/" + repository.owner() + "/" + repository.name()));
            }
            catch (IOException ex) {
                throw new IllegalArgumentException("The repository's visibility could not be read.");
            }
            if (!GitHubPages.isPublic(body)) {
                throw new IllegalArgumentException("The repository is not public.");
            }
        }
        CommandResult remote = gitAnonymous("ls-remote", "--exit-code", repository.url(), "HEAD");
        if (remote.exit() != 0) {
            throw new IllegalArgumentException("The repository could not be read without logging in.");
        }
    }

    private void requireSsh(Repository repository) {
        CommandResult login = this.commands.run(List.of("ssh", "-o", "BatchMode=yes", "-o",
                "StrictHostKeyChecking=accept-new", "-T", "git@" + repository.host()), false);
        boolean authenticated = login.exit() == 0 || login.text().contains("successfully authenticated");
        if (!authenticated) {
            log.info("SSH login to {} is not set up, so the checkout stays uncommitted", repository.host());
            throw new IllegalArgumentException(
                    "This machine cannot log in to the host over SSH, so the checkout stays uncommitted.");
        }
    }

    private void requireIdentity() {
        if (config("user.name").isBlank()) {
            throw new IllegalArgumentException("git user.name is not set.");
        }
        if (config("user.email").isBlank()) {
            throw new IllegalArgumentException("git user.email is not set.");
        }
    }

    private String config(String key) {
        CommandResult result = git("config", "--global", "--get", key);
        return result.exit() == 0 ? result.out().strip() : "";
    }

    private Path checkedOut(String url, String session) {
        Path directory = directory(repository(url), session(session));
        if (!Files.isDirectory(directory)) {
            throw new IllegalArgumentException("The repository is not checked out.");
        }
        return directory;
    }

    /** One path segment, or null when {@code session} is blank. A slash or {@code ..} is refused. */
    private static String session(String session) {
        if (session == null || session.isBlank()) {
            return null;
        }
        String value = session.trim();
        if (value.equals(".") || value.equals("..") || !SAFE.matcher(value).matches()) {
            throw new IllegalArgumentException("The session id has to be one path segment.");
        }
        return value;
    }

    private String origin(Path directory) {
        CommandResult result = git("-C", directory.toString(), "remote", "get-url", "origin");
        if (result.exit() != 0) {
            return null;
        }
        return result.out().strip();
    }

    private Path directory(Repository repository, String session) {
        Path directory = session == null ? this.root.resolve(repository.owner()).resolve(repository.name())
                : this.root.resolve(session).resolve(repository.name());
        directory = directory.normalize();
        if (!directory.startsWith(this.root)) {
            throw new IllegalArgumentException("The checkout is outside the workspace.");
        }
        return directory;
    }

    private Repository repository(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("A repository url is required.");
        }
        String trimmed = url.trim();
        URI uri;
        try {
            uri = URI.create(trimmed);
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("The repository url has to be https.");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null || uri.getHost() == null
                || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("The repository url has to be https.");
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (!SAFE.matcher(host).matches() || host.startsWith("-") || host.startsWith(".")) {
            throw new IllegalArgumentException("The repository url needs a host and an owner and a name.");
        }
        String raw = uri.getPath() == null ? "" : uri.getPath();
        List<String> segments = Stream.of(raw.split("/")).filter(segment -> !segment.isEmpty()).toList();
        if (segments.size() != 2) {
            throw new IllegalArgumentException("The repository url needs a host and an owner and a name.");
        }
        String owner = segments.get(0);
        String name = segments.get(1);
        if (name.endsWith(".git")) {
            name = name.substring(0, name.length() - 4);
        }
        if (!SAFE.matcher(owner).matches() || !SAFE.matcher(name).matches() || name.isEmpty()) {
            throw new IllegalArgumentException("The repository url needs a host and an owner and a name.");
        }
        return new Repository(canonical(trimmed), host, owner, name);
    }

    private static String canonical(String url) {
        String value = url.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.endsWith(".git")) {
            value = value.substring(0, value.length() - 4);
        }
        return value;
    }

    private CommandResult gitAnonymous(String... args) {
        List<String> command = new ArrayList<>();
        command.add("git");
        command.add("-c");
        command.add("credential.helper=");
        command.addAll(List.of(args));
        return this.commands.run(command, true);
    }

    private CommandResult git(String... args) {
        List<String> command = new ArrayList<>();
        command.add("git");
        command.addAll(List.of(args));
        return this.commands.run(command, false);
    }

    private static void delete(Path directory) {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(directory)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                }
                catch (IOException ex) {
                    throw new IllegalArgumentException("The failed checkout could not be removed.");
                }
            });
        }
        catch (IOException ex) {
            throw new IllegalArgumentException("The failed checkout could not be removed.");
        }
    }

    /** One public https repository: its URL, host, owner, and name. */
    public record Repository(String url, String host, String owner, String name) {
    }

    /** The text and exit code of one local command. */
    public record CommandResult(int exit, String out, String err) {

        /** Standard output and standard error, in that order. */
        public String text() {
            return this.out + this.err;
        }
    }

    /** Runs a local command. {@code anonymous} turns credential helpers off. */
    public interface Commands {

        CommandResult run(List<String> command, boolean anonymous);
    }

    /** Reads the body of one URL. Used for GitHub's public-repository check. */
    public interface Pages {

        String body(URI uri) throws IOException;
    }
}
