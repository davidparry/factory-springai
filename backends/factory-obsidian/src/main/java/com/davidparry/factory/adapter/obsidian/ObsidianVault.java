package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.TextDigest;

/**
 * The factory's folder in a vault: a folder of notes per context, an {@value #EPISODES} folder with
 * a folder of notes per agent, and a {@code .factory} folder, hidden from Obsidian, for the
 * factory's own files: the write lock, the id counter and the last access times.
 *
 * <p>Writers take a lock shared by every repository on the same folder in this JVM, then a file lock
 * that other processes on this host honour. Each file is written beside its target and moved over
 * it in one step, so a reader, the factory's or Obsidian's, sees the old file or the new one, never
 * half of one.
 */
final class ObsidianVault {

    static final String NOTE = ".md";

    /** The folder of episodes, which no context folder is named, since none starts with an underscore. */
    static final String EPISODES = "_episodes";

    /** Ids already fit to be folder names: lowercase, so case-insensitive file systems keep them apart. */
    private static final Pattern PLAIN = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");

    /** Names Windows keeps for devices, which no folder can take there. */
    private static final Pattern RESERVED = Pattern.compile("con|prn|aux|nul|com[0-9]|lpt[0-9]");

    private static final int SLUG_LENGTH = 48;

    private static final ConcurrentMap<Path, ReentrantLock> WRITERS = new ConcurrentHashMap<>();

    private final Path folder;

    private final Path factory;

    private final Path counter;

    private final Path lockFile;

    private final Path accessed;

    ObsidianVault(Path folder) {
        this.folder = folder.toAbsolutePath().normalize();
        this.factory = this.folder.resolve(".factory");
        this.counter = this.factory.resolve("next-id");
        this.lockFile = this.factory.resolve("lock");
        this.accessed = this.factory.resolve("accessed");
    }

    Path folder() {
        return this.folder;
    }

    /** Creates the folders if they are missing; every call that touches the vault starts here. */
    void open() throws IOException {
        Files.createDirectories(this.accessed);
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

    Path contextFolder(ContextId context) {
        return this.folder.resolve(folderName(context));
    }

    /** The folder of an agent's episodes, named as a context's folder is. */
    Path episodeFolder(AgentId agent) {
        return this.folder.resolve(EPISODES).resolve(folderName(agent.value(), "agent"));
    }

    /**
     * The context folders, each a folder of the factory's folder whose name does not start with a dot,
     * other than the folder of episodes.
     */
    List<Path> contextFolders() throws IOException {
        try (Stream<Path> entries = Files.list(this.folder)) {
            return entries.filter(Files::isDirectory).filter(ObsidianVault::visible)
                    .filter(path -> !path.getFileName().toString().equals(EPISODES)).sorted().toList();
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

    /**
     * The next id to assign, or empty when the counter is missing or holds no positive whole number.
     * Proposition notes are named by a GUID and do not read this counter.
     */
    OptionalLong nextId() throws IOException {
        try {
            long next = Long.parseLong(Files.readString(this.counter).strip());
            return next > 0 ? OptionalLong.of(next) : OptionalLong.empty();
        }
        catch (NoSuchFileException | NumberFormatException ex) {
            return OptionalLong.empty();
        }
    }

    void nextId(long next) throws IOException {
        write(this.counter, next + "\n");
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

    /**
     * The folder a context's notes live in: the id itself when it is already a plain folder name,
     * otherwise a readable slug of it and eight hex digits of its SHA-256, so two ids that slug alike
     * still get folders of their own. A note counts for a context only in that context's folder and
     * only while its {@code factory-context} names that context.
     */
    static String folderName(ContextId context) {
        return folderName(context.value(), "context");
    }

    /** The folder named for {@code id}, or for {@code fallback} when no letter or digit of it is left. */
    private static String folderName(String id, String fallback) {
        if (PLAIN.matcher(id).matches() && !RESERVED.matcher(id).matches()) {
            return id;
        }
        String slug = id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        slug = slug.substring(0, Math.min(slug.length(), SLUG_LENGTH)).replaceAll("^-+|-+$", "");
        return (slug.isEmpty() ? fallback : slug) + "-" + TextDigest.sha256(id).substring(0, 8);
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
