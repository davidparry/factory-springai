package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

import org.jspecify.annotations.Nullable;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * What one testing step's writes in one checkout replaced, so the step can be taken back. It holds
 * every file the checkout had when the step's first write there began, outside the Git directory and
 * build output, and a copy of each file a write may change or create, taken before the write: its
 * content, or that it was not there. Taking the step back restores each copy and removes each file
 * that was not there. A file a write reports changing that has no copy is taken as new when the
 * checkout did not have it, and left as it is when it did. A path outside the checkout is ignored.
 *
 * <p>The journal keeps all of it in a folder of its own, outside the checkout, so it lasts as long as
 * the checkout does and a restarted factory takes the step back as the first one would have. Its index
 * is replaced whole, never left half written. Taking the step back removes the folder, so taking it
 * back again changes nothing; dropping the journal removes the folder and keeps what the writes left.
 */
final class CheckoutJournal {

    /** Directories the listing does not enter: Git's own, and the build output of Maven, Gradle and npm. */
    private static final Set<String> SKIPPED = Set.of(".git", "target", "build", ".gradle", "node_modules");

    /** The checkout's files when the journal began, relative to the checkout. */
    static final String EXISTED = "existed.json";

    /** Each path noted, oldest first, with the number of its copy, or none when it was not there. */
    static final String INDEX = "index.json";

    /** The folder the copies are kept in, each named by its number. */
    static final String COPIES = "copies";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path root;

    private final Path folder;

    private final Set<Path> existed;

    private final Map<Path, Optional<Integer>> copies = new LinkedHashMap<>();

    private CheckoutJournal(Path root, Path folder, Set<Path> existed) {
        this.root = root;
        this.folder = folder;
        this.existed = existed;
    }

    /**
     * The journal kept in {@code folder} for the checkout at {@code checkout}: the one a step began
     * there, or a new one that lists the files the checkout has now.
     */
    static CheckoutJournal open(Path checkout, Path folder) {
        Path root = checkout.toAbsolutePath().normalize();
        Path existed = folder.resolve(EXISTED);
        if (Files.isRegularFile(existed)) {
            CheckoutJournal journal = new CheckoutJournal(root, folder, new HashSet<>(
                    read(existed, new TypeReference<List<String>>() {
                    }).stream().map(root::resolve).toList()));
            read(folder.resolve(INDEX), new TypeReference<List<Noted>>() {
            }).forEach(noted -> journal.copies.put(root.resolve(noted.path()), Optional.ofNullable(noted.copy())));
            return journal;
        }
        CheckoutJournal journal = new CheckoutJournal(root, folder, list(root));
        io("Could not keep a journal in " + folder, () -> Files.createDirectories(folder.resolve(COPIES)));
        journal.save();
        replace(existed, journal.existed.stream().map(file -> root.relativize(file).toString()).sorted().toList());
        return journal;
    }

    /** Removes the journal kept in {@code folder}, leaving every file as the writes left it. */
    static void drop(Path folder) {
        if (Files.exists(folder)) {
            io("Could not remove the journal in " + folder, () -> Files.walkFileTree(folder, new SimpleFileVisitor<>() {

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException failure) throws IOException {
                    Files.delete(dir);
                    return FileVisitResult.CONTINUE;
                }
            }));
        }
    }

    /** Keeps a copy of {@code path}, relative to the checkout, before a write that may change or create it. */
    void note(String path) {
        resolve(path).ifPresent(this::copy);
    }

    /** Keeps a delivery backup only for a safe checkout path, failing closed rather than skipping it. */
    void noteDelivery(Path path) throws IOException {
        copy(DeliveryCheckout.checkedFile(this.root, path));
    }

    /** Keeps a copy of every file under {@code directory}, relative to the checkout. */
    void noteTree(String directory) {
        Optional<Path> dir = resolve(directory).filter(Files::isDirectory);
        if (dir.isPresent()) {
            io("Could not read " + dir.get(), () -> {
                try (Stream<Path> files = Files.walk(dir.get())) {
                    return files.filter(Files::isRegularFile).toList();
                }
            }).forEach(this::copy);
        }
    }

    /** A write reported changing {@code path}: one with no copy is new, unless the checkout had it. */
    void changed(String path) {
        Optional<Path> found = resolve(path).filter(file -> !this.copies.containsKey(file) && !this.existed.contains(file));
        if (found.isPresent()) {
            this.copies.put(found.get(), Optional.empty());
            save();
        }
    }

    /** Restores each copy, newest first, removes each file that was not there, and then the journal's folder. */
    void undo() {
        List<Map.Entry<Path, Optional<Integer>>> noted = new ArrayList<>(this.copies.entrySet());
        UncheckedIOException failure = null;
        for (Map.Entry<Path, Optional<Integer>> entry : noted.reversed()) {
            try {
                restore(entry.getKey(), entry.getValue());
            }
            catch (UncheckedIOException ex) {
                if (failure == null) {
                    failure = ex;
                }
                else {
                    failure.addSuppressed(ex);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
        this.copies.clear();
        drop(this.folder);
    }

    private void restore(Path file, Optional<Integer> copy) {
        io("Could not take back the write of " + file, () -> {
            DeliveryCheckout.checkParents(this.root, file);
            if (copy.isPresent()) {
                Files.createDirectories(file.getParent());
                Files.copy(this.folder.resolve(COPIES).resolve(copy.get().toString()), file,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            }
            else if (!Files.isDirectory(file, NOFOLLOW_LINKS)) {
                Files.deleteIfExists(file);
            }
            return file;
        });
    }

    private void copy(Path file) {
        if (!this.copies.containsKey(file)) {
            Optional<Integer> copy = Optional.empty();
            if (Files.isRegularFile(file, NOFOLLOW_LINKS)) {
                int number = this.copies.size();
                io("Could not read " + file, () -> Files.copy(file, this.folder.resolve(COPIES).resolve(
                        Integer.toString(number)), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES,
                        NOFOLLOW_LINKS));
                copy = Optional.of(number);
            }
            this.copies.put(file, copy);
            save();
        }
    }

    private void save() {
        replace(this.folder.resolve(INDEX), this.copies.entrySet().stream()
                .map(entry -> new Noted(this.root.relativize(entry.getKey()).toString(), entry.getValue().orElse(null)))
                .toList());
    }

    private Optional<Path> resolve(String path) {
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        try {
            Path file = this.root.resolve(path).normalize();
            return file.startsWith(this.root) && !file.equals(this.root) ? Optional.of(file) : Optional.empty();
        }
        catch (InvalidPathException ex) {
            return Optional.empty();
        }
    }

    private static Set<Path> list(Path root) {
        Set<Path> existed = new HashSet<>();
        if (Files.isDirectory(root)) {
            io("Could not list the files of " + root, () -> Files.walkFileTree(root, new SimpleFileVisitor<>() {

                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
                    return !dir.equals(root) && SKIPPED.contains(dir.getFileName().toString())
                            ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    existed.add(file);
                    return FileVisitResult.CONTINUE;
                }
            }));
        }
        return existed;
    }

    /** Writes {@code value} to {@code file} as JSON through a file beside it, so a reader finds the old or the new. */
    private static void replace(Path file, Object value) {
        Path next = file.resolveSibling(file.getFileName() + ".next");
        io("Could not write " + file, () -> {
            Files.writeString(next, JSON.writeValueAsString(value));
            return Files.move(next, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        });
    }

    private static <T> T read(Path file, TypeReference<T> type) {
        return io("Could not read " + file, () -> JSON.readValue(Files.readString(file), type));
    }

    private static <T> T io(String failure, Io<T> action) {
        try {
            return action.run();
        }
        catch (IOException ex) {
            throw new UncheckedIOException(failure, ex);
        }
    }

    /** One path the journal noted, relative to the checkout, and the number of its copy, or none. */
    record Noted(String path, @Nullable Integer copy) {
    }

    /** A file operation that may fail. */
    @FunctionalInterface
    private interface Io<T> {

        T run() throws IOException;
    }
}
