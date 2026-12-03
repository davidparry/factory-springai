package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;

import com.davidparry.factory.adapter.longterm.PropositionCodec;
import com.davidparry.factory.adapter.longterm.StoredPropositionRepository;

/**
 * DICE propositions as notes in an Obsidian vault, one note per proposition in a folder per
 * context. Writes hold the vault's lock, so two processes on one host never interleave a write. A
 * proposition's embedding and the last time it was read are kept beside the notes, so reading a
 * note never rewrites it.
 *
 * <p>Notes are read again only when their file changes, so an edit made in Obsidian counts from
 * the next read. A note that no longer makes a proposition, sits in another context's folder, or
 * repeats the id of another note in its folder, is skipped with a warning that names its folder,
 * its file and the reason, never its text. The vault is never rewritten to repair it, and a save
 * writes beside a note it cannot read rather than over it. When two notes in a folder claim one
 * id, the one named for that id wins, then the one changed last.
 *
 * <p>The vault must sit on a local disk of one host: file locks are not reliable on network
 * shares, and a sync tool may copy a note while the factory writes it.
 */
public final class ObsidianPropositions extends StoredPropositionRepository {

    private static final Logger log = LoggerFactory.getLogger(ObsidianPropositions.class);

    private static final JsonMapper JSON = JsonMapper.shared();

    private final ObsidianVault vault;

    private final Clock clock;

    /** Every note read so far, by path, with the file it was read from. */
    private final Map<Path, Note> notes = new HashMap<>();

    /** Where each id was found last. */
    private final Map<String, Path> located = new HashMap<>();

    /** The access times and embeddings read so far, by the file they were read from. */
    private final Map<Path, Entries> entries = new HashMap<>();

    /** Notes already reported as repeating another note's id. */
    private final Set<Path> repeats = new HashSet<>();

    /**
     * @param folder the factory's folder in the vault; nothing is created until the first call
     * @param embeddings what propositions are embedded with, or {@code null} to search by their words only
     * @param clock when a proposition is read
     */
    public ObsidianPropositions(Path folder, EmbeddingService embeddings, Clock clock) {
        super(embeddings);
        this.vault = new ObsidianVault(Objects.requireNonNull(folder, "folder"));
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    protected synchronized void put(Proposition proposition, float[] embedding) {
        String id = proposition.getId();
        Path folder = this.vault.contextFolder(proposition.getContextIdValue());
        vault(() -> this.vault.exclusively(() -> {
            Optional<Path> previous = locate(id);
            Path target = previous.filter(path -> path.getParent().equals(folder))
                .orElseGet(() -> this.vault.newNote(folder, id));
            this.vault.write(target, ObsidianNotes.write(proposition));
            this.notes.remove(target);
            this.located.put(id, target);
            if (previous.isPresent() && !previous.get().equals(target)) {
                forget(previous.get(), id);
            }
            record(this.vault.embeddingFile(folder), ObsidianPropositions::isEmbedding,
                    entry(id, PropositionCodec.vector(embedding)));
            record(this.vault.accessFile(folder), ObsidianPropositions::isInstant, entry(id, null));
            return null;
        }));
    }

    @Override
    protected synchronized Optional<Stored> get(String id) {
        return vault(() -> {
            Optional<Path> path = locate(id);
            return path.isPresent() ? Optional.of(stored(path.get(), this.notes.get(path.get()).proposition()))
                    : Optional.empty();
        });
    }

    @Override
    protected synchronized List<Stored> all() {
        return vault(() -> {
            List<Stored> all = new ArrayList<>();
            for (Path folder : this.vault.contextFolders()) {
                all.addAll(storedIn(folder, null));
            }
            return all;
        });
    }

    @Override
    protected synchronized List<Stored> inContext(String context) {
        return vault(() -> storedIn(this.vault.contextFolder(context), context));
    }

    @Override
    protected synchronized boolean remove(String id) {
        return vault(() -> this.vault.exclusively(() -> {
            Optional<Path> path = locate(id);
            if (path.isPresent()) {
                forget(path.get(), id);
            }
            return path.isPresent();
        }));
    }

    @Override
    protected synchronized int size() {
        return all().size();
    }

    /**
     * Records when each proposition was read beside its note, rather than rewriting the note. A
     * failure is logged rather than thrown, so a vault that cannot take the times still answers.
     */
    @Override
    public synchronized void touchAccessed(Collection<String> ids) {
        List<String> wanted = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (wanted.isEmpty()) {
            return;
        }
        String at = this.clock.instant().toString();
        try {
            vault(() -> this.vault.exclusively(() -> {
                Map<Path, Map<String, String>> byFolder = new LinkedHashMap<>();
                for (String id : wanted) {
                    Optional<Path> path = locate(id);
                    if (path.isPresent()) {
                        byFolder.computeIfAbsent(path.get().getParent(), folder -> new HashMap<>()).put(id, at);
                    }
                }
                for (Map.Entry<Path, Map<String, String>> folder : byFolder.entrySet()) {
                    record(this.vault.accessFile(folder.getKey()), ObsidianPropositions::isInstant, folder.getValue());
                }
                return null;
            }));
        }
        catch (UncheckedIOException ex) {
            log.warn("Could not record when {} propositions were read in the Obsidian vault folder {}: {}",
                    wanted.size(), this.vault.folder(), ex.getCause().toString());
        }
    }

    /** The factory's folder in the vault. */
    Path folder() {
        return this.vault.folder();
    }

    /** What the vault holds, for the startup check; reading it also warns about every note skipped. */
    synchronized Survey survey() throws IOException {
        this.vault.open();
        int contexts = 0;
        int readable = 0;
        int unreadable = 0;
        for (Path folder : this.vault.contextFolders()) {
            contexts++;
            readable += refresh(folder).size();
            unreadable += (int) this.notes.entrySet().stream()
                .filter(note -> note.getKey().getParent().equals(folder) && note.getValue().proposition() == null)
                .count();
        }
        return new Survey(this.vault.folder(), contexts, readable, unreadable, Files.isWritable(this.vault.folder()));
    }

    /** The propositions noted in {@code folder}, of {@code context} only when it is not null. */
    private List<Stored> storedIn(Path folder, String context) throws IOException {
        List<Stored> found = new ArrayList<>();
        for (Path path : refresh(folder).values()) {
            Proposition proposition = this.notes.get(path).proposition();
            if (context == null || context.equals(proposition.getContextIdValue())) {
                found.add(stored(path, proposition));
            }
        }
        return found;
    }

    private Stored stored(Path path, Proposition proposition) throws IOException {
        Path folder = path.getParent();
        String id = proposition.getId();
        String at = recorded(this.vault.accessFile(folder), ObsidianPropositions::isInstant).get(id);
        Proposition read = at == null ? proposition : ObsidianNotes.accessed(proposition, Instant.parse(at));
        return new Stored(read, PropositionCodec.vector(
                recorded(this.vault.embeddingFile(folder), ObsidianPropositions::isEmbedding).get(id)));
    }

    private void forget(Path path, String id) throws IOException {
        this.vault.delete(path);
        this.notes.remove(path);
        this.located.remove(id);
        record(this.vault.embeddingFile(path.getParent()), ObsidianPropositions::isEmbedding, entry(id, null));
        record(this.vault.accessFile(path.getParent()), ObsidianPropositions::isInstant, entry(id, null));
    }

    /** Where the note with this id is: its last known folder first, then every folder. */
    private Optional<Path> locate(String id) throws IOException {
        Path known = this.located.get(id);
        if (known != null) {
            Path found = refresh(known.getParent()).get(id);
            if (found != null) {
                return Optional.of(found);
            }
        }
        for (Path folder : this.vault.contextFolders()) {
            Path found = refresh(folder).get(id);
            if (found != null) {
                return Optional.of(found);
            }
        }
        return Optional.empty();
    }

    /** The readable notes in a folder by id, re-reading only the files that changed. */
    private Map<String, Path> refresh(Path folder) throws IOException {
        List<Path> files = this.vault.notes(folder);
        Set<Path> present = new HashSet<>(files);
        this.notes.keySet().removeIf(path -> path.getParent().equals(folder) && !present.contains(path));
        this.repeats.removeIf(path -> path.getParent().equals(folder) && !present.contains(path));
        Map<String, Path> byId = new LinkedHashMap<>();
        for (Path file : files) {
            Optional<Note> note = read(file);
            if (note.isEmpty() || note.get().proposition() == null) {
                continue;
            }
            String id = note.get().proposition().getId();
            Path held = byId.get(id);
            Path kept = held == null ? file : preferred(id, held, file);
            byId.put(id, kept);
            if (held != null) {
                reportRepeat(id, kept.equals(file) ? held : file);
            }
        }
        this.located.putAll(byId);
        return byId;
    }

    private Path preferred(String id, Path one, Path other) {
        String canonical = ObsidianVault.fileName(id) + ObsidianVault.NOTE;
        if (one.getFileName().toString().equals(canonical)) {
            return one;
        }
        if (other.getFileName().toString().equals(canonical)) {
            return other;
        }
        return this.notes.get(other).modified().compareTo(this.notes.get(one).modified()) > 0 ? other : one;
    }

    private void reportRepeat(String id, Path skipped) {
        if (this.repeats.add(skipped)) {
            log.warn("Skipped the note {} in the vault folder '{}': another note there already holds proposition {}",
                    skipped.getFileName(), skipped.getParent().getFileName(), id);
        }
    }

    /** The note at {@code file}, read again only if the file changed; empty if it has just gone. */
    private Optional<Note> read(Path file) throws IOException {
        BasicFileAttributes attributes;
        try {
            attributes = Files.readAttributes(file, BasicFileAttributes.class);
        }
        catch (NoSuchFileException ex) {
            this.notes.remove(file);
            return Optional.empty();
        }
        Note cached = this.notes.get(file);
        if (cached != null && cached.isFrom(attributes)) {
            return Optional.of(cached);
        }
        Proposition proposition = null;
        try {
            proposition = filed(file, ObsidianNotes.read(Files.readString(file)));
        }
        catch (ObsidianNotes.UnreadableNote ex) {
            skip(file, ex.getMessage());
        }
        catch (CharacterCodingException ex) {
            skip(file, "it is not UTF-8 text");
        }
        catch (NoSuchFileException ex) {
            this.notes.remove(file);
            return Optional.empty();
        }
        Note note = new Note(attributes.fileKey(), attributes.lastModifiedTime(), attributes.size(), proposition);
        this.notes.put(file, note);
        return Optional.of(note);
    }

    /** {@code proposition} when its note sits in its context's folder; a note counts only there. */
    private Proposition filed(Path file, Proposition proposition) {
        if (this.vault.contextFolder(proposition.getContextIdValue()).equals(file.getParent())) {
            return proposition;
        }
        skip(file, "it holds a proposition of a context kept in another folder");
        return null;
    }

    private static void skip(Path file, String reason) {
        log.warn("Skipped the note {} in the vault folder '{}': {}", file.getFileName(),
                file.getParent().getFileName(), reason);
    }

    /**
     * What a file of the factory's own holds, by proposition id, keeping only the values {@code valid}
     * accepts; nothing when it is missing or unreadable.
     */
    private Map<String, String> recorded(Path file, Predicate<String> valid) throws IOException {
        BasicFileAttributes attributes;
        try {
            attributes = Files.readAttributes(file, BasicFileAttributes.class);
        }
        catch (NoSuchFileException ex) {
            this.entries.remove(file);
            return Map.of();
        }
        Entries cached = this.entries.get(file);
        if (cached != null && cached.isFrom(attributes)) {
            return cached.values();
        }
        Map<String, String> values = parse(file, Files.readString(file), valid);
        this.entries.put(file, new Entries(attributes.fileKey(), attributes.lastModifiedTime(), attributes.size(), values));
        return values;
    }

    private static Map<String, String> parse(Path file, String json, Predicate<String> valid) {
        JsonNode tree;
        try {
            tree = JSON.readTree(json);
        }
        catch (RuntimeException ex) {
            log.warn("Ignored the unreadable file {} beside the notes", file.getFileName());
            return Map.of();
        }
        Map<String, String> values = new HashMap<>();
        int ignored = 0;
        for (Map.Entry<String, JsonNode> entry : tree.properties()) {
            if (entry.getValue().isString() && valid.test(entry.getValue().asString())) {
                values.put(entry.getKey(), entry.getValue().asString());
            }
            else {
                ignored++;
            }
        }
        if (ignored > 0) {
            log.warn("Ignored {} unreadable entries of the file {} beside the notes", ignored, file.getFileName());
        }
        return values;
    }

    /**
     * Writes {@code updates} into the file, removing each id whose value is null; a file they leave as
     * it was is not rewritten.
     */
    private void record(Path file, Predicate<String> valid, Map<String, String> updates) throws IOException {
        Map<String, String> before = recorded(file, valid);
        Map<String, String> values = new TreeMap<>(before);
        updates.forEach((id, value) -> {
            if (value == null) {
                values.remove(id);
            }
            else {
                values.put(id, value);
            }
        });
        if (!values.equals(before)) {
            this.vault.write(file, JSON.writeValueAsString(values) + "\n");
        }
    }

    private static Map<String, String> entry(String id, String value) {
        Map<String, String> entry = new HashMap<>();
        entry.put(id, value);
        return entry;
    }

    private static boolean isInstant(String value) {
        try {
            Instant.parse(value);
            return true;
        }
        catch (DateTimeParseException ex) {
            return false;
        }
    }

    private static boolean isEmbedding(String value) {
        try {
            return PropositionCodec.vector(value) != null;
        }
        catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /** Opens the vault and runs {@code work}, an I/O failure thrown unchecked for the repository to name. */
    private <T> T vault(ObsidianVault.Work<T> work) {
        try {
            this.vault.open();
            return work.run();
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** A note as read from a file; {@code proposition} is null when the note makes none here. */
    private record Note(Object fileKey, FileTime modified, long size, Proposition proposition) {

        boolean isFrom(BasicFileAttributes attributes) {
            return Objects.equals(this.fileKey, attributes.fileKey()) && this.modified.equals(attributes.lastModifiedTime())
                    && this.size == attributes.size();
        }
    }

    /** A file of the factory's own as read, by proposition id. */
    private record Entries(Object fileKey, FileTime modified, long size, Map<String, String> values) {

        boolean isFrom(BasicFileAttributes attributes) {
            return Objects.equals(this.fileKey, attributes.fileKey()) && this.modified.equals(attributes.lastModifiedTime())
                    && this.size == attributes.size();
        }
    }

    /** What a look over the whole vault found. */
    record Survey(Path folder, int contexts, int notes, int unreadable, boolean writable) {
    }
}
