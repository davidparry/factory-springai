package com.davidparry.factory.adapter.improvement;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;

/**
 * Commits an allowlisted edit with git plumbing. {@code hash-object}, {@code mktree},
 * {@code commit-tree}, and {@code update-ref} write the object database and one {@code improve/}
 * ref. They do not check out a branch, and they do not change the index or the working tree.
 */
public final class LocalChangeBranch implements LocalChanges {

    private static final Logger log = LoggerFactory.getLogger(LocalChangeBranch.class);

    /** Stored when the branch ref could not be written. The diff is still returned. */
    static final String LOCAL_FAILED = "A local branch was not created.";

    private static final Duration GIT_TIMEOUT = Duration.ofSeconds(20);

    private final Path repository;

    private final Duration timeout;

    public LocalChangeBranch(Path repository) {
        this(repository, GIT_TIMEOUT);
    }

    /** {@code timeout} is how long one git command may run before it is killed. */
    LocalChangeBranch(Path repository, Duration timeout) {
        this.repository = repository.toAbsolutePath().normalize();
        this.timeout = timeout;
    }

    /**
     * The git root at {@code start}, or {@code start} itself when no {@code .git} is found walking
     * up. A blank workspace uses the process directory, which {@code run.sh} sets to the repository.
     */
    public static Path repository(Path start) {
        Path current = start.toAbsolutePath().normalize();
        while (current != null) {
            Path git = current.resolve(".git");
            if (Files.isDirectory(git) || Files.isRegularFile(git)) {
                return current;
            }
            current = current.getParent();
        }
        return start.toAbsolutePath().normalize();
    }

    @Override
    public Prepared prepare(String work, String agent, List<FileEdit> edits) {
        if (!GitHubChangePublisher.allowed(edits) || (edits.stream()
                .anyMatch(edit -> GitHubChangePublisher.packPath(edit.path()))
                && !GitHubChangePublisher.allowed(agent, ChangeKind.PACK, edits,
                        GitHubChangePublisher.installedPackPaths(agent)))
                || edits.stream().anyMatch(edit -> !GitHubChangePublisher.configurationEdit(edit))) {
            return Prepared.none();
        }
        try {
            return commit(work, agent, edits);
        }
        catch (InterruptedException ex) {
            log.warn("local improvement branch was not created ({})", ex.getClass().getName());
            Prepared failed = failed(edits);
            Thread.currentThread().interrupt();
            return failed;
        }
        catch (IOException | RuntimeException ex) {
            log.warn("local improvement branch was not created ({})", ex.getClass().getName());
            return failed(edits);
        }
    }

    @Override
    public String preview(List<FileEdit> edits) {
        if (edits == null || edits.isEmpty() || !GitHubChangePublisher.allowed(edits)
                || edits.stream().anyMatch(edit -> !GitHubChangePublisher.configurationEdit(edit))) {
            return null;
        }
        StringBuilder diff = new StringBuilder();
        for (FileEdit edit : edits) {
            diff.append(unified(edit.path(), read(edit.path()), edit.content()));
        }
        return diff.isEmpty() ? null : diff.toString();
    }

    private Prepared commit(String work, String agent, List<FileEdit> edits) throws IOException, InterruptedException {
        String head = git(null, Set.of(0), "rev-parse", "--verify", "HEAD").strip();
        String branch = GitHubChangePublisher.branch(work, agent);
        String current = git(null, Set.of(0, 1), "symbolic-ref", "--quiet", "HEAD").strip();
        if (("refs/heads/" + branch).equals(current)) {
            return new Prepared(null, preview(edits), LOCAL_FAILED + " " + branch + " is checked out.");
        }
        Map<String, String> entries = entries(git(null, Set.of(0), "ls-tree", "-r", "--full-tree", head));
        if (edits.stream().anyMatch(edit -> GitHubChangePublisher.packPath(edit.path())
                && !entries.getOrDefault(edit.path(), "").startsWith("100644 blob "))) {
            return new Prepared(null, null, "The pack file is missing from the local base commit.");
        }
        for (FileEdit edit : edits) {
            String sha = git(edit.content().getBytes(StandardCharsets.UTF_8), Set.of(0), "hash-object", "-w", "--stdin")
                    .strip();
            entries.put(edit.path(), "100644 blob " + sha);
        }
        String tree = writeTree(root(entries));
        String message = "Improve " + agent + " for " + work;
        String commit = git(null, Set.of(0), "commit-tree", tree, "-p", head, "-m", message).strip();
        git(null, Set.of(0), "update-ref", "refs/heads/" + branch, commit);
        String diff = git(null, Set.of(0), "diff", "--no-color", head, commit);
        if (diff.isBlank()) {
            diff = preview(edits);
        }
        log.info("improvement branch {} created for {}", branch, agent);
        return new Prepared(branch, diff, null);
    }

    private Prepared failed(List<FileEdit> edits) {
        return new Prepared(null, preview(edits), LOCAL_FAILED);
    }

    /** {@code ls-tree} prints each entry as its mode, type and object, then a tab and the path. */
    private static Map<String, String> entries(String listing) {
        Map<String, String> entries = new TreeMap<>();
        for (String line : listing.split("\n", -1)) {
            if (line.isBlank()) {
                continue;
            }
            int tab = line.indexOf('\t');
            entries.put(line.substring(tab + 1), line.substring(0, tab));
        }
        return entries;
    }

    /**
     * One git tree holds a single path segment. {@code ls-tree -r} is flat, so each directory is
     * written with its own {@code mktree} and linked from its parent.
     */
    private String writeTree(Node node) throws IOException, InterruptedException {
        List<String> names = new ArrayList<>();
        names.addAll(node.files.keySet());
        names.addAll(node.dirs.keySet());
        names.sort((left, right) -> sortKey(node, left).compareTo(sortKey(node, right)));
        StringBuilder body = new StringBuilder();
        for (String name : names) {
            if (node.files.containsKey(name)) {
                body.append(node.files.get(name)).append('\t').append(name).append('\n');
            }
            else {
                String sha = writeTree(node.dirs.get(name));
                body.append("040000 tree ").append(sha).append('\t').append(name).append('\n');
            }
        }
        return git(body.toString().getBytes(StandardCharsets.UTF_8), Set.of(0), "mktree").strip();
    }

    private static String sortKey(Node node, String name) {
        return node.dirs.containsKey(name) ? name + "/" : name;
    }

    private static Node root(Map<String, String> entries) {
        Node root = new Node();
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            String[] parts = entry.getKey().split("/");
            Node current = root;
            for (int i = 0; i < parts.length - 1; i++) {
                current = current.dirs.computeIfAbsent(parts[i], name -> new Node());
            }
            current.files.put(parts[parts.length - 1], entry.getValue());
        }
        return root;
    }

    /** One directory in the tree being built. {@code files} values are {@code mktree} modes and blobs. */
    private static final class Node {

        private final Map<String, Node> dirs = new TreeMap<>();

        private final Map<String, String> files = new TreeMap<>();
    }

    /** Only paths {@link GitHubChangePublisher#allowed} passes are read, and those stay inside the repository. */
    private String read(String path) {
        try {
            Path file = this.repository.resolve(path).normalize();
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                return "";
            }
            Path real = file.toRealPath();
            if (!real.startsWith(this.repository.toRealPath()) || Files.size(real) > 100_000) {
                return "";
            }
            return Files.readString(real);
        }
        catch (IOException ex) {
            return "";
        }
    }

    private static String unified(String path, String before, String after) {
        if (before.equals(after)) {
            return "";
        }
        List<String> oldLines = lines(before);
        List<String> newLines = lines(after);
        StringBuilder diff = new StringBuilder();
        diff.append("diff --git a/").append(path).append(" b/").append(path).append('\n');
        if (oldLines.isEmpty()) {
            diff.append("new file mode 100644\n");
            diff.append("--- /dev/null\n");
        }
        else {
            diff.append("--- a/").append(path).append('\n');
        }
        diff.append("+++ b/").append(path).append('\n');
        diff.append("@@ -").append(oldLines.isEmpty() ? "0,0" : "1," + oldLines.size());
        diff.append(" +").append(newLines.isEmpty() ? "0,0" : "1," + newLines.size()).append(" @@\n");
        for (String line : oldLines) {
            diff.append('-').append(line).append('\n');
        }
        for (String line : newLines) {
            diff.append('+').append(line).append('\n');
        }
        return diff.toString();
    }

    private static List<String> lines(String text) {
        if (text.isEmpty()) {
            return List.of();
        }
        String[] parts = text.split("\n", -1);
        int end = text.endsWith("\n") ? parts.length - 1 : parts.length;
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < end; i++) {
            lines.add(parts[i]);
        }
        return lines;
    }

    private String git(byte[] input, Set<Integer> ok, String... args) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add("git");
        command.addAll(List.of(args));
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(this.repository.toFile());
        Map<String, String> environment = builder.environment();
        environment.put("GIT_TERMINAL_PROMPT", "0");
        environment.put("GIT_AUTHOR_NAME", "factory");
        environment.put("GIT_AUTHOR_EMAIL", "factory@localhost");
        environment.put("GIT_COMMITTER_NAME", "factory");
        environment.put("GIT_COMMITTER_EMAIL", "factory@localhost");
        environment.put("GIT_DIR", this.repository.resolve(".git").toString());
        environment.put("GIT_WORK_TREE", this.repository.toString());
        Path out = Files.createTempFile("factory-git-out", ".txt");
        Path err = Files.createTempFile("factory-git-err", ".txt");
        builder.redirectOutput(out.toFile());
        builder.redirectError(err.toFile());
        try {
            Process process = builder.start();
            // git writes to files, never to a pipe this thread reads, so it cannot stall while its input is written.
            try (OutputStream stdin = process.getOutputStream()) {
                if (input != null) {
                    stdin.write(input);
                }
            }
            if (!process.waitFor(this.timeout.toNanos(), TimeUnit.NANOSECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("git " + args[0] + " timed out");
            }
            if (!ok.contains(process.exitValue())) {
                String message = Files.readString(err).strip();
                throw new IllegalStateException("git %s exited %d %s".formatted(args[0], process.exitValue(),
                        message.substring(0, Math.min(message.length(), 180))).strip());
            }
            return Files.readString(out);
        }
        finally {
            Files.deleteIfExists(out);
            Files.deleteIfExists(err);
        }
    }
}
