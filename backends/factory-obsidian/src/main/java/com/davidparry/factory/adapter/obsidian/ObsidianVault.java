package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The factory's folder in a vault: a folder of notes per context, and a {@code .factory} folder,
 * hidden from Obsidian, for the factory's own files: the write lock, the last access times and the
 * embeddings.
 *
 * <p>Writers take a lock shared by every repository on the same folder in this JVM, then a file lock
 * that other processes on this host honour. Each file is written beside its target and moved over
 * it in one step, so a reader, the factory's or Obsidian's, sees the old file or the new one, never
 * half of one.
 */
final class ObsidianVault {

    static final String NOTE = ".md";

    /** Ids already fit to be file names: lowercase, so case-insensitive file systems keep them apart. */
    private static final Pattern PLAIN = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");

    /** Names Windows keeps for devices, which no file or folder can take there. */
    private static final Pattern RESERVED = Pattern.compile("con|prn|aux|nul|com[0-9]|lpt[0-9]");

    private static final int SLUG_LENGTH = 48;

    private static final ConcurrentMap<Path, ReentrantLock> WRITERS = new ConcurrentHashMap<>();

    private final Path folder;

    private final Path factory;

    private final Path lockFile;

    private final Path accessed;

    private final Path embeddings;

    ObsidianVault(Path folder) {
        this.folder = folder.toAbsolutePath().normalize();
        this.factory = this.folder.resolve(".factory");
        this.lockFile = this.factory.resolve("lock");
        this.accessed = this.factory.resolve("accessed");
        this.embeddings = this.factory.resolve("embeddings");
    }

    Path folder() {
        return this.folder;
    }

    /** Creates the folders if they are missing; every call that touches the vault starts here. */
    void open() throws IOException {
        Files.createDirectories(this.accessed);
        Files.createDirectories(this.embeddings);
    }

    /** Runs {@code work} while holding this JVM's lock on the folder and the cross-process file lock. */
    <T> T exclusively(Work<T> work) throws IOException {
        ReentrantLock writer = WRITERS.computeIfAbsent(this.folder.toRealPath(), path -> new ReentrantLock());
        writer.lock();
        try (FileChannel channel = FileChannel.open(this.lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            channel.lock();
            return work.run();
        }
        finally {
            writer.unlock();
        }
    }

    Path contextFolder(String context) {
        return this.folder.resolve(fileName(context));
    }

    /**
     * Where a new note for the proposition {@code id} goes in {@code contextFolder}: named for the id,
     * with a number after it when a file already takes that name, so a note a person left unreadable
     * is never written over.
     */
    Path newNote(Path contextFolder, String id) {
        String name = fileName(id);
        Path note = contextFolder.resolve(name + NOTE);
        for (int copy = 2; Files.exists(note, LinkOption.NOFOLLOW_LINKS); copy++) {
            note = contextFolder.resolve(name + "-" + copy + NOTE);
        }
        return note;
    }

    /** The context folders, each a folder of the factory's folder whose name does not start with a dot. */
    List<Path> contextFolders() throws IOException {
        try (Stream<Path> entries = Files.list(this.folder)) {
            return entries.filter(Files::isDirectory).filter(ObsidianVault::visible).sorted().toList();
        }
    }

    /** The notes in a context folder, none when the folder does not exist yet. */
    List<Path> notes(Path contextFolder) throws IOException {
        try (Stream<Path> entries = Files.list(contextFolder)) {
            return entries.filter(ObsidianVault::visible).filter(path -> path.getFileName().toString().endsWith(NOTE))
                    .filter(Files::isRegularFile).sorted().toList();
        }
        catch (NoSuchFileException ex) {
            return List.of();
        }
    }

    Path accessFile(Path contextFolder) {
        return this.accessed.resolve(contextFolder.getFileName() + ".json");
    }

    Path embeddingFile(Path contextFolder) {
        return this.embeddings.resolve(contextFolder.getFileName() + ".json");
    }

    /** Writes {@code content} to {@code target} in one step, creating its folder if needed. */
    void write(Path target, String content) throws IOException {
        Files.createDirectories(target.getParent());
        Path temporary = target.resolveSibling("." + target.getFileName() + "." + UUID.randomUUID() + ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE)) {
                ByteBuffer bytes = StandardCharsets.UTF_8.encode(content);
                while (bytes.hasRemaining()) {
                    channel.write(bytes);
                }
                channel.force(true);
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        }
        finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Removes {@code target}, and says whether it was there. */
    boolean delete(Path target) throws IOException {
        return Files.deleteIfExists(target);
    }

    /**
     * The file or folder name an id takes: the id itself when it is already a plain name, otherwise a
     * readable slug of it and eight hex digits of its SHA-256, so two ids that slug alike still get
     * names of their own. A note counts for a context only in that context's folder and only while
     * the proposition it holds names that context.
     */
    static String fileName(String id) {
        if (PLAIN.matcher(id).matches() && !RESERVED.matcher(id).matches()) {
            return id;
        }
        String slug = id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        slug = slug.substring(0, Math.min(slug.length(), SLUG_LENGTH)).replaceAll("^-+|-+$", "");
        return (slug.isEmpty() ? "context" : slug) + "-" + shortHash(id);
    }

    private static String shortHash(String id) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(id.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 4);
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Every Java runtime provides SHA-256", ex);
        }
    }

    private static boolean visible(Path path) {
        return !path.getFileName().toString().startsWith(".");
    }

    /** Work done under the vault's write lock. */
    @FunctionalInterface
    interface Work<T> {

        T run() throws IOException;
    }
}
