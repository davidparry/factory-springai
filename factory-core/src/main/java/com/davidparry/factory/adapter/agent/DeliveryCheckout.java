package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFileAttributeView;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.testing.ProjectFacts;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

/** Files the factory may replace for delivery and the working inputs that verification must not change. */
final class DeliveryCheckout {

    private static final Set<String> OUTPUTS = Set.of("target", "build", ".gradle", "node_modules");

    private static final Set<Path> STATE = Set.of(Path.of(".git"), Path.of(".spec/state.json"),
            Path.of(".spec/memory.json"), Path.of(".spec/deps"));

    private DeliveryCheckout() {
    }

    static Path root(Path sandbox, String session, String repository) throws IOException {
        Path work = sandbox.toRealPath().resolve(segment(session));
        Path checkout = work.resolve(segment(repository));
        if (!Files.isDirectory(work, NOFOLLOW_LINKS) || !Files.isDirectory(checkout, NOFOLLOW_LINKS)) {
            throw invalid("a delivery checkout is missing or is not a real directory");
        }
        return checkout.toRealPath();
    }

    static Path segment(String value) {
        Path path = relative(value);
        if (path.getNameCount() != 1) {
            throw invalid("a delivery checkout name is not one path segment");
        }
        return path;
    }

    static Path relative(String value) {
        if (value == null || value.isBlank() || value.indexOf('\\') >= 0 || value.indexOf(':') >= 0) {
            throw invalid("a delivery path is not a canonical relative path");
        }
        try {
            Path relative = Path.of(value);
            if (relative.isAbsolute() || !relative.toString().equals(value) || !relative.equals(relative.normalize())
                    || relative.startsWith("..") || value.chars().anyMatch(Character::isISOControl)) {
                throw invalid("a delivery path is not a canonical relative path");
            }
            return relative;
        }
        catch (InvalidPathException ex) {
            throw invalid("a delivery path is not a canonical relative path");
        }
    }

    static Path production(ProjectFacts.Checkout checkout, ProjectFacts.Target target, String value) {
        Path path = relative(value);
        String file = path.getFileName().toString();
        if (file.length() <= ".java".length() || !file.endsWith(".java")
                || path.startsWith("requirements") || path.startsWith("design")
                || StreamSupport.stream(path.spliterator(), false).anyMatch(part -> part.toString().startsWith("."))
                || ignored(path, exclusions(checkout))
                || target.unit().layout().production().stream().noneMatch(root -> below(path, root))
                || checkout.units().stream().anyMatch(unit -> testPath(path, unit.layout()))) {
            throw invalid("the delivery path is not a Java file under the named unit's production roots");
        }
        return path;
    }

    private static boolean testPath(Path path, ProjectFacts.Layout layout) {
        return layout.tests().stream().anyMatch(root -> below(path, root))
                || layout.testResources().stream().anyMatch(root -> below(path, root))
                || below(path, layout.features());
    }

    private static boolean below(Path path, String root) {
        if (root.isBlank()) {
            return false;
        }
        Path dir = relative(root);
        return !path.equals(dir) && path.startsWith(dir);
    }

    /** Checks every component without following a link. The leaf may be missing, but not a special file. */
    static Path checkedFile(Path root, Path relative) throws IOException {
        Path file = root.resolve(relative);
        checkParents(root, file);
        BasicFileAttributes attributes = attributes(file);
        if (attributes != null && (!attributes.isRegularFile()
                || !file.toRealPath().equals(root.toRealPath().resolve(relative)))) {
            throw invalid("a delivery file is not a canonical regular file");
        }
        return file;
    }

    /** Rollback may replace a linked leaf, but must never traverse a linked directory. */
    static void checkParents(Path root, Path file) throws IOException {
        if (!file.equals(file.normalize()) || !file.startsWith(root) || file.equals(root)) {
            throw new IOException("path escapes the checkout");
        }
        Path dir = file.getParent();
        for (Path parent = root; ; parent = parent.resolve(dir.getName(parent.getNameCount()))) {
            BasicFileAttributes attributes = attributes(parent);
            if (attributes != null && !attributes.isDirectory()) {
                throw new IOException("a checkout path crosses a link or non-directory");
            }
            if (parent.equals(dir)) {
                return;
            }
        }
    }

    @Nullable
    private static BasicFileAttributes attributes(Path path) throws IOException {
        try {
            return Files.readAttributes(path, BasicFileAttributes.class, NOFOLLOW_LINKS);
        }
        catch (NoSuchFileException ex) {
            return null;
        }
    }

    @Nullable
    static String content(Path root, Path path) throws IOException {
        Path file = checkedFile(root, path);
        try (var reader = new InputStreamReader(Files.newInputStream(file, NOFOLLOW_LINKS),
                     StandardCharsets.UTF_8.newDecoder());
             var text = new StringWriter()) {
            reader.transferTo(text);
            return text.toString();
        }
        catch (NoSuchFileException ex) {
            return null;
        }
    }

    /** Renames an independent inode over the destination, leaving any hard-link peers untouched. */
    static void replace(Path root, Path path, String content) throws IOException {
        Path file = checkedFile(root, path);
        Files.createDirectories(file.getParent());
        Path scratch = Files.createTempFile(file.getParent(), ".delivery-", ".writing");
        try {
            Files.writeString(scratch, content);
            PosixFileAttributeView permissions = Files.getFileAttributeView(file, PosixFileAttributeView.class,
                    NOFOLLOW_LINKS);
            if (permissions != null && Files.exists(file, NOFOLLOW_LINKS)) {
                Files.setPosixFilePermissions(scratch, permissions.readAttributes().permissions());
            }
            Files.move(scratch, checkedFile(root, path), ATOMIC_MOVE, REPLACE_EXISTING);
        }
        finally {
            Files.deleteIfExists(scratch);
        }
    }

    /** Hashes working inputs, not build outputs, factory state or regular Finder metadata files. */
    static String fingerprint(Map<String, Path> roots, ProjectFacts facts) throws IOException {
        MessageDigest snapshot = digest();
        for (ProjectFacts.Checkout checkout : facts.checkouts().stream()
                .sorted(Comparator.comparing(ProjectFacts.Checkout::repository)).toList()) {
            Path root = roots.get(checkout.repository());
            Set<Path> excluded = exclusions(checkout);
            field(snapshot, "checkout");
            field(snapshot, checkout.repository());
            for (Map.Entry<Path, BasicFileAttributes> input : inputs(root, excluded).entrySet()) {
                Path path = input.getKey();
                Path file = root.resolve(path);
                field(snapshot, "input");
                field(snapshot, path.toString());
                if (input.getValue().isSymbolicLink()) {
                    Path resolved = file.toRealPath();
                    if (!resolved.startsWith(root) || ignored(root.relativize(resolved), excluded)
                            || (finderMetadata(resolved) && Files.isRegularFile(resolved, NOFOLLOW_LINKS))) {
                        throw invalid("a delivery input links outside the working inputs");
                    }
                    field(snapshot, "link");
                    field(snapshot, Files.readSymbolicLink(file).toString());
                }
                else if (input.getValue().isRegularFile()) {
                    field(snapshot, Files.isExecutable(file) ? "executable" : "file");
                    MessageDigest contents = digest();
                    try (var stream = new DigestInputStream(Files.newInputStream(file, NOFOLLOW_LINKS), contents)) {
                        stream.transferTo(OutputStream.nullOutputStream());
                    }
                    snapshot.update(contents.digest());
                }
                else {
                    throw invalid("a delivery input is not a regular file or a link");
                }
            }
        }
        return HexFormat.of().formatHex(snapshot.digest());
    }

    private static Map<Path, BasicFileAttributes> inputs(Path root, Set<Path> excluded) throws IOException {
        Map<Path, BasicFileAttributes> paths = new TreeMap<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
                return ignored(root.relativize(dir), excluded) ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                Path path = root.relativize(file);
                if (!ignored(path, excluded) && !(attributes.isRegularFile() && finderMetadata(path))) {
                    paths.put(path, attributes);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return paths;
    }

    private static boolean finderMetadata(Path path) {
        return path.getFileName() != null && ".DS_Store".equals(path.getFileName().toString());
    }

    private static Set<Path> exclusions(ProjectFacts.Checkout checkout) {
        List<Path> manifests = checkout.units().stream().map(unit -> unit.build().file()).filter(file -> !file.isBlank())
                .map(DeliveryCheckout::relative).toList();
        Set<Path> excluded = new HashSet<>(STATE);
        Stream.concat(Stream.of(Path.of("")), manifests.stream().map(Path::getParent).filter(Objects::nonNull))
                .flatMap(root -> OUTPUTS.stream().map(root::resolve))
                // A nested unit can itself have a conventional output directory's name.
                .filter(output -> manifests.stream().noneMatch(file -> file.startsWith(output)))
                .forEach(excluded::add);
        return excluded;
    }

    private static boolean ignored(Path path, Set<Path> excluded) {
        return excluded.stream().anyMatch(path::startsWith);
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is required for delivery fingerprints", ex);
        }
    }

    private static void field(MessageDigest digest, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update((byte) (bytes.length >>> 24));
        digest.update((byte) (bytes.length >>> 16));
        digest.update((byte) (bytes.length >>> 8));
        digest.update((byte) bytes.length);
        digest.update(bytes);
    }

    static StepFailureException invalid(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
