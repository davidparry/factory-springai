package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * Propositions as notes in an Obsidian vault, one note per proposition in a folder per context.
 * Ids are random GUIDs, and a new note is named by its id. Writes
 * hold the vault's lock, and a save checks the context's notes on disk while holding it, so a
 * context never gains two active propositions about one subject, whichever process writes.
 *
 * <p>Notes are read again only when their file changes, so an edit made in Obsidian counts from
 * the next read. A note that no longer makes a proposition, or repeats the id of another note in
 * its folder, is skipped with a warning that names its folder, its file and the reason, never its
 * text; the vault is never rewritten to repair it. When two notes in a folder claim one id, the one
 * named {@code <id>.md} wins, then the one changed last.
 *
 * <p>The vault must sit on a local disk of one host: file locks are not reliable on network
 * shares, and a sync tool may copy a note while the factory writes it.
 */
public final class ObsidianPropositionRepository implements PropositionRepository {

    private static final Logger log = LoggerFactory.getLogger(ObsidianPropositionRepository.class);

    private static final JsonMapper JSON = JsonMapper.shared();

    private final ObsidianVault vault;

    /** Every note read so far, by path, with the file it was read from. */
    private final Map<Path, Note> notes = new HashMap<>();

    /** Where each id was found last. */
    private final Map<UUID, Path> located = new HashMap<>();

    /** The access times read so far, by the file they were read from. */
    private final Map<Path, Access> accessed = new HashMap<>();

    /** Notes already reported as repeating another note's id. */
    private final Set<Path> repeats = new HashSet<>();

    /** @param folder the factory's folder in the vault; nothing is created until the first call */
    public ObsidianPropositionRepository(Path folder) {
        this.vault = new ObsidianVault(Objects.requireNonNull(folder, "folder"));
    }

    @Override
    public synchronized Proposition save(Proposition proposition) {
        Objects.requireNonNull(proposition, "proposition");
        try {
            this.vault.open();
            return this.vault.exclusively(() -> proposition.id() == null ? insert(proposition) : update(proposition));
        }
        catch (IOException ex) {
            throw new IllegalStateException(
                    "Proposition in context '%s' could not be written".formatted(proposition.context()),
                    new UncheckedIOException(ex));
        }
    }

    @Override
    public synchronized Optional<Proposition> findById(UUID id) {
        try {
            this.vault.open();
            Optional<Path> path = locate(id);
            if (path.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(withAccess(this.notes.get(path.get()).proposition(), access(path.get().getParent())));
        }
        catch (IOException ex) {
            throw new IllegalStateException("Proposition %s could not be read".formatted(id),
                    new UncheckedIOException(ex));
        }
    }

    @Override
    public synchronized List<Proposition> query(PropositionQuery query, Instant now) {
        Objects.requireNonNull(query, "query");
        return query.select(propositionsIn(query.contextId()), now);
    }

    @Override
    public synchronized List<Proposition> findBySubject(ContextId context, String subject) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(subject, "subject");
        return propositionsIn(context).stream()
                .filter(proposition -> proposition.subject().equals(subject))
                .sorted(Comparator.comparing(Proposition::created))
                .toList();
    }

    @Override
    public synchronized void touchAccessed(Collection<UUID> ids, Instant now) {
        Objects.requireNonNull(ids, "ids");
        Objects.requireNonNull(now, "now");
        List<UUID> wanted = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (wanted.isEmpty()) {
            return;
        }
        try {
            this.vault.open();
            this.vault.exclusively(() -> {
                Map<Path, Map<UUID, Instant>> byFolder = new LinkedHashMap<>();
                for (UUID id : wanted) {
                    Optional<Path> path = locate(id);
                    if (path.isPresent()) {
                        byFolder.computeIfAbsent(path.get().getParent(), folder -> new HashMap<>()).put(id, now);
                    }
                }
                for (Map.Entry<Path, Map<UUID, Instant>> folder : byFolder.entrySet()) {
                    recordAccess(folder.getKey(), folder.getValue());
                }
                return null;
            });
        }
        catch (IOException ex) {
            throw new IllegalStateException("Proposition access times could not be written",
                    new UncheckedIOException(ex));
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

    private Proposition insert(Proposition proposition) throws IOException {
        refuseSecondActive(proposition, load(proposition.context()));
        Proposition saved = proposition.withId(UUID.randomUUID());
        store(this.vault.contextFolder(proposition.context()).resolve(saved.id() + ObsidianVault.NOTE), saved);
        return saved;
    }

    private Proposition update(Proposition proposition) throws IOException {
        UUID id = proposition.id();
        Path path = locate(id).orElseThrow(() -> new IllegalStateException("Proposition %s is not stored".formatted(id)));
        ContextId owner = this.notes.get(path).proposition().context();
        if (!owner.equals(proposition.context())) {
            throw new IllegalStateException("Proposition %s belongs to context '%s'; it cannot move to '%s'"
                    .formatted(id, owner, proposition.context()));
        }
        refuseSecondActive(proposition, load(owner));
        store(path, proposition);
        return proposition;
    }

    private void store(Path path, Proposition proposition) throws IOException {
        this.vault.write(path, ObsidianNotes.write(proposition));
        this.notes.remove(path);
        this.located.put(proposition.id(), path);
        recordAccess(path.getParent(), Map.of(proposition.id(), proposition.lastAccessed()));
    }

    private static void refuseSecondActive(Proposition proposition, List<Proposition> held) {
        if (proposition.status() == PropositionStatus.ACTIVE && held.stream()
                .anyMatch(other -> !other.id().equals(proposition.id()) && other.status() == PropositionStatus.ACTIVE
                        && other.subject().equals(proposition.subject()))) {
            throw new IllegalStateException("Context '%s' already holds an active proposition on that subject"
                    .formatted(proposition.context()));
        }
    }

    private List<Proposition> propositionsIn(ContextId context) {
        try {
            this.vault.open();
            return load(context);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Propositions in context '%s' could not be read".formatted(context),
                    new UncheckedIOException(ex));
        }
    }

    /** The context's propositions, from the notes in its folder that name it. */
    private List<Proposition> load(ContextId context) throws IOException {
        Path folder = this.vault.contextFolder(context);
        Map<UUID, Instant> times = access(folder);
        List<Proposition> found = new ArrayList<>();
        for (Path path : refresh(folder).values()) {
            Proposition proposition = this.notes.get(path).proposition();
            if (proposition.context().equals(context)) {
                found.add(withAccess(proposition, times));
            }
        }
        return found;
    }

    /** Where the note with this id is: its last known folder first, then every folder. */
    private Optional<Path> locate(UUID id) throws IOException {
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
    private Map<UUID, Path> refresh(Path folder) throws IOException {
        List<Path> files = this.vault.notes(folder);
        Set<Path> present = new HashSet<>(files);
        this.notes.keySet().removeIf(path -> path.getParent().equals(folder) && !present.contains(path));
        this.repeats.removeIf(path -> path.getParent().equals(folder) && !present.contains(path));
        Map<UUID, Path> byId = new LinkedHashMap<>();
        for (Path file : files) {
            Optional<Note> note = read(file);
            if (note.isEmpty() || note.get().proposition() == null) {
                continue;
            }
            UUID id = note.get().proposition().id();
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

    private Path preferred(UUID id, Path one, Path other) {
        String canonical = id + ObsidianVault.NOTE;
        if (one.getFileName().toString().equals(canonical)) {
            return one;
        }
        if (other.getFileName().toString().equals(canonical)) {
            return other;
        }
        FileTime changed = this.notes.get(other).stamp().modified();
        return changed.compareTo(this.notes.get(one).stamp().modified()) > 0 ? other : one;
    }

    private void reportRepeat(UUID id, Path skipped) {
        if (this.repeats.add(skipped)) {
            log.warn("Skipped the note {} in the vault folder '{}': another note there already has factory-id {}",
                    skipped.getFileName(), skipped.getParent().getFileName(), id);
        }
    }

    /** The note at {@code file}, read again only if the file changed; empty if it has just gone. */
    private Optional<Note> read(Path file) throws IOException {
        try {
            Stamp stamp = Stamp.of(Files.readAttributes(file, BasicFileAttributes.class));
            Note cached = this.notes.get(file);
            if (cached != null && cached.stamp().equals(stamp)) {
                return Optional.of(cached);
            }
            Note note = new Note(stamp, proposition(file));
            this.notes.put(file, note);
            return Optional.of(note);
        }
        catch (NoSuchFileException ex) {
            this.notes.remove(file);
            return Optional.empty();
        }
    }

    /** The proposition the note at {@code file} makes, or null, after a warning, when it makes none. */
    private static Proposition proposition(Path file) throws IOException {
        try {
            return ObsidianNotes.read(Files.readString(file));
        }
        catch (ObsidianNotes.UnreadableNote ex) {
            skip(file, ex.getMessage());
        }
        catch (CharacterCodingException ex) {
            skip(file, "it is not UTF-8 text");
        }
        return null;
    }

    private static void skip(Path file, String reason) {
        log.warn("Skipped the note {} in the vault folder '{}': {}", file.getFileName(),
                file.getParent().getFileName(), reason);
    }

    private Map<UUID, Instant> access(Path folder) throws IOException {
        Path file = this.vault.accessFile(folder);
        Stamp stamp;
        try {
            stamp = Stamp.of(Files.readAttributes(file, BasicFileAttributes.class));
        }
        catch (NoSuchFileException ex) {
            this.accessed.remove(file);
            return Map.of();
        }
        Access cached = this.accessed.get(file);
        if (cached != null && cached.stamp().equals(stamp)) {
            return cached.times();
        }
        Map<UUID, Instant> times = accessTimes(file, Files.readString(file));
        this.accessed.put(file, new Access(stamp, times));
        return times;
    }

    private static Map<UUID, Instant> accessTimes(Path file, String json) {
        Map<UUID, Instant> times = new HashMap<>();
        try {
            for (Map.Entry<String, JsonNode> entry : JSON.readTree(json).properties()) {
                times.put(UUID.fromString(entry.getKey()), Instant.parse(entry.getValue().asString()));
            }
        }
        catch (RuntimeException ex) {
            log.warn("Ignored the unreadable access times in {}; propositions there count as last read when revised",
                    file.getFileName());
            return Map.of();
        }
        return times;
    }

    private void recordAccess(Path folder, Map<UUID, Instant> updates) throws IOException {
        Map<UUID, Instant> times = new TreeMap<>(access(folder));
        times.putAll(updates);
        Map<String, String> document = new LinkedHashMap<>();
        times.forEach((id, at) -> document.put(id.toString(), at.toString()));
        this.vault.write(this.vault.accessFile(folder), JSON.writeValueAsString(document) + "\n");
    }

    private static Proposition withAccess(Proposition proposition, Map<UUID, Instant> times) {
        Instant at = times.get(proposition.id());
        return at == null ? proposition : proposition.accessed(at);
    }

    /** Which version of a file was read: a file with the same key, time and size has not changed since. */
    private record Stamp(Object fileKey, FileTime modified, long size) {

        static Stamp of(BasicFileAttributes attributes) {
            return new Stamp(attributes.fileKey(), attributes.lastModifiedTime(), attributes.size());
        }
    }

    /** A note as read from a file; {@code proposition} is null when the note makes none. */
    private record Note(Stamp stamp, Proposition proposition) {
    }

    /** A folder's last access times as read from their file. */
    private record Access(Stamp stamp, Map<UUID, Instant> times) {
    }

    /** What a look over the whole vault found. */
    record Survey(Path folder, int contexts, int notes, int unreadable, boolean writable) {
    }
}
