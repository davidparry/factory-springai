package com.davidparry.factory.domain.readiness;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.memory.TextDigest;

/**
 * The restore point of one checkout's spec catalog: the SHA-256 of
 * {@code requirements/requirements.json} and the files it includes, and the local branch and commit
 * that hold those bytes. The commit is not pushed and does not use the git server's SSH gate.
 */
public final class SpecCheckpoint {

    private static final Pattern ALREADY_NUMBERED = Pattern.compile("(?i)AC-\\d+\\s*[:.)\\-].*");

    private SpecCheckpoint() {
    }

    /** SHA-256 of {@code bytes}, as lowercase hex. */
    public static String hash(byte[] bytes) {
        return TextDigest.sha256(bytes);
    }

    /**
     * SHA-256 of the catalog at {@code catalog}. A catalog that includes no other file hashes as its
     * bytes, so a hash recorded before catalogs were split still matches. Otherwise it is the hash of
     * one line per file, in catalog order: the file's path and its own hash, or {@code missing} for a
     * file the catalog names that is not there.
     */
    public static String treeHash(Path catalog) throws IOException {
        byte[] root = Files.readAllBytes(catalog);
        List<String> files;
        try {
            files = SpecDocument.load(catalog).files();
        }
        catch (IOException ex) {
            return hash(root);
        }
        if (files.size() == 1) {
            return hash(root);
        }
        Path folder = catalog.toAbsolutePath().getParent();
        StringBuilder text = new StringBuilder(files.getFirst()).append(' ').append(hash(root)).append('\n');
        for (String path : files.subList(1, files.size())) {
            Path file = folder.resolve(path);
            text.append(path).append(' ')
                    .append(Files.isRegularFile(file) ? hash(Files.readAllBytes(file)) : "missing")
                    .append('\n');
        }
        return hash(text.toString().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Acceptance-criterion lines in the catalog and the files it includes, {@code AC-1: ...}. Empty
     * when the root is absent. A criterion that already starts with its id is kept as written.
     */
    public static List<String> lines(Path catalog) {
        return lines(catalog, List.of());
    }

    /**
     * The acceptance-criterion lines of the requirements that are not in {@code before} as they are
     * now: added since, or reworded. Each criterion is numbered by its place among every criterion in
     * the catalog, so leaving the others out does not renumber it. Asks have no criteria of their own.
     */
    public static List<String> lines(Path catalog, Collection<SpecDocument.Entry> before) {
        if (!Files.isRegularFile(catalog)) {
            return List.of();
        }
        List<SpecDocument.Entry> entries;
        try {
            entries = SpecDocument.load(catalog).entries();
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not read " + catalog, ex);
        }
        Set<String> unchanged = new HashSet<>();
        before.forEach(entry -> unchanged.add(entry.id() + "\n" + entry.wording()));
        List<String> lines = new ArrayList<>();
        int number = 1;
        for (SpecDocument.Entry entry : entries) {
            if (entry.ask()) {
                continue;
            }
            boolean changed = !unchanged.contains(entry.id() + "\n" + entry.wording());
            for (String criterion : entry.criteria()) {
                String text = criterion.strip();
                if (text.isEmpty()) {
                    continue;
                }
                if (changed) {
                    lines.add(ALREADY_NUMBERED.matcher(text).matches() ? text : "AC-" + number + ": " + text);
                }
                number++;
            }
        }
        return List.copyOf(lines);
    }

    /** Commits {@code checkout} on {@code factory/<session>} and reads the branch and commit back. */
    public static Point commit(Path checkout, Path catalog, String remote, String session, int version,
            String contentHash) {
        String branch = "factory/" + session;
        git(checkout, "checkout", "-B", branch);
        git(checkout, "add", "-A");
        commitOrEmpty(checkout);
        String head = git(checkout, "rev-parse", "HEAD");
        String current = git(checkout, "rev-parse", "--abbrev-ref", "HEAD");
        return new Point(checkout.toString(), catalog.toString(), remote, contentHash, current,
                Integer.toString(version), head);
    }

    /** The proposition text: one field a line, so a later pass can read the recorded hash back. */
    public static String text(Point point) {
        return "checkout: " + point.checkout() + "\n"
                + "catalog: " + point.catalog() + "\n"
                + "remote: " + point.remote() + "\n"
                + "content-hash: " + point.contentHash() + "\n"
                + "branch: " + point.branch() + "\n"
                + "version: " + point.version() + "\n"
                + "commit: " + point.commit() + "\n";
    }

    /** The point {@link #text} wrote. A missing field is refused. */
    public static Point parse(String text) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (String line : text.split("\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                fields.put(line.substring(0, colon).strip(), line.substring(colon + 1).strip());
            }
        }
        for (String key : List.of("checkout", "catalog", "remote", "content-hash", "branch", "version", "commit")) {
            if (!fields.containsKey(key) || fields.get(key).isBlank()) {
                throw new IllegalArgumentException("A spec record needs " + key);
            }
        }
        return new Point(fields.get("checkout"), fields.get("catalog"), fields.get("remote"),
                fields.get("content-hash"), fields.get("branch"), fields.get("version"), fields.get("commit"));
    }

    private static void commitOrEmpty(Path checkout) {
        Command command = run(checkout, "commit", "-m", "Record the spec catalog.");
        if (command.code() == 0) {
            return;
        }
        String output = command.output();
        if (output.contains("nothing to commit")) {
            return;
        }
        throw failed("commit", output);
    }

    private static String git(Path checkout, String... args) {
        Command command = run(checkout, args);
        if (command.code() != 0) {
            throw failed(args[0], command.output());
        }
        return command.output().strip();
    }

    private static Command run(Path checkout, String... args) {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);
        if (Thread.currentThread().isInterrupted()) {
            throw new IllegalStateException("git was interrupted");
        }
        try {
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(checkout.toFile());
            builder.environment().put("GIT_AUTHOR_NAME", "factory");
            builder.environment().put("GIT_AUTHOR_EMAIL", "factory@localhost");
            builder.environment().put("GIT_COMMITTER_NAME", "factory");
            builder.environment().put("GIT_COMMITTER_EMAIL", "factory@localhost");
            builder.redirectErrorStream(true);
            Process process = builder.start();
            // The read ends at EOF, which is the exit, so the wait below is already over.
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            process.onExit().join();
            return new Command(process.exitValue(), output);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not run git", ex);
        }
    }

    private static IllegalStateException failed(String command, String output) {
        return new IllegalStateException("git " + command + " failed: " + output.strip());
    }

    private record Command(int code, String output) {
    }

    /**
     * One recorded catalog: where it lives, the remote it came from, and the commit that restores it.
     */
    public record Point(String checkout, String catalog, String remote, String contentHash, String branch,
            String version, String commit) {
    }
}
