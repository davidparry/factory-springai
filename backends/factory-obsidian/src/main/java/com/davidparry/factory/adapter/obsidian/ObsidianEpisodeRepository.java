package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

/**
 * Episodes as notes in an Obsidian vault, one note per episode, named by its id, in a folder per
 * agent under {@value ObsidianVault#EPISODES}. A recording holds the vault's lock and writes a note
 * only where there is none, so an episode recorded again, by whichever process, keeps its first note.
 *
 * <p>Notes are read again only when their file changes, so an edit made in Obsidian counts from the
 * next query. A note that no longer makes an episode, or makes one whose id is not its file's name,
 * is skipped with a warning that names its folder, its file and the reason, never its text.
 *
 * <p>The vault must sit on a local disk of one host, as for propositions.
 */
public final class ObsidianEpisodeRepository implements EpisodeRepository {

    private static final Logger log = LoggerFactory.getLogger(ObsidianEpisodeRepository.class);

    private final ObsidianVault vault;

    /** Every note read so far, by path, with the file it was read from. */
    private final Map<Path, Note> notes = new HashMap<>();

    /** @param folder the factory's folder in the vault; nothing is created until the first call */
    public ObsidianEpisodeRepository(Path folder) {
        this.vault = new ObsidianVault(Objects.requireNonNull(folder, "folder"));
    }

    @Override
    public synchronized boolean record(Episode episode) {
        Objects.requireNonNull(episode, "episode");
        Path note = this.vault.episodeFolder(episode.agent()).resolve(episode.id() + ObsidianVault.NOTE);
        try {
            this.vault.open();
            return this.vault.exclusively(() -> {
                if (Files.exists(note)) {
                    return false;
                }
                this.vault.write(note, ObsidianNotes.write(episode));
                return true;
            });
        }
        catch (IOException ex) {
            throw new IllegalStateException("The episode of step '%s' of work '%s' could not be written"
                    .formatted(episode.step().value(), episode.work().value()), new UncheckedIOException(ex));
        }
    }

    @Override
    public synchronized List<Episode> query(EpisodeQuery query) {
        Objects.requireNonNull(query, "query");
        try {
            this.vault.open();
            Path folder = this.vault.episodeFolder(query.agent());
            List<Path> files = this.vault.notes(folder);
            Set<Path> present = new HashSet<>(files);
            this.notes.keySet().removeIf(path -> path.getParent().equals(folder) && !present.contains(path));
            List<Episode> found = new ArrayList<>();
            for (Path file : files) {
                Episode episode = read(file);
                if (episode != null && query.matches(episode)) {
                    found.add(episode);
                }
            }
            return found.stream().sorted(Episode.NEWEST_FIRST).limit(query.limit()).toList();
        }
        catch (IOException ex) {
            throw new IllegalStateException("The episodes of agent '%s' could not be read"
                    .formatted(query.agent().value()), new UncheckedIOException(ex));
        }
    }

    /** The episode the note at {@code file} makes, read again only if the file changed; null if it makes none. */
    private Episode read(Path file) throws IOException {
        try {
            Stamp stamp = Stamp.of(Files.readAttributes(file, BasicFileAttributes.class));
            Note cached = this.notes.get(file);
            if (cached != null && cached.stamp().equals(stamp)) {
                return cached.episode();
            }
            Note note = new Note(stamp, episode(file));
            this.notes.put(file, note);
            return note.episode();
        }
        catch (NoSuchFileException ex) {
            this.notes.remove(file);
            return null;
        }
    }

    /** The episode the note at {@code file} makes, or null, after a warning, when it makes none. */
    private static Episode episode(Path file) throws IOException {
        try {
            Episode episode = ObsidianNotes.readEpisode(Files.readString(file));
            if ((episode.id() + ObsidianVault.NOTE).equals(file.getFileName().toString())) {
                return episode;
            }
            skip(file, "the episode it makes has another id than its name");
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
        log.warn("Skipped the episode note {} in the vault folder '{}': {}", file.getFileName(),
                file.getParent().getFileName(), reason);
    }

    /** Which version of a file was read: a file with the same key, time and size has not changed since. */
    private record Stamp(Object fileKey, FileTime modified, long size) {

        static Stamp of(BasicFileAttributes attributes) {
            return new Stamp(attributes.fileKey(), attributes.lastModifiedTime(), attributes.size());
        }
    }

    /** A note as read from a file; {@code episode} is null when the note makes none. */
    private record Note(Stamp stamp, Episode episode) {
    }
}
