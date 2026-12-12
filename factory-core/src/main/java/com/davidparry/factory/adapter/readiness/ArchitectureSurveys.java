package com.davidparry.factory.adapter.readiness;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.readiness.ArchitectureArea;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureLayout;
import com.davidparry.factory.domain.readiness.ArchitectureLayout.Planned;
import com.davidparry.factory.domain.readiness.ArchitectureRecord;
import com.davidparry.factory.domain.readiness.AreaBrief;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;

/**
 * Builds the architecture index from checkouts already on disk, reuses a stored picture when the
 * source fingerprint still matches, and stores the narrative the survey model writes. An area is
 * read one at a time, and only an area whose files changed is written again.
 */
public final class ArchitectureSurveys {

    private static final int INPUT_LIMIT = 12_000;

    private final ArchitectureMemory memory;

    public ArchitectureSurveys(ArchitectureMemory memory) {
        this.memory = memory == null ? ArchitectureMemory.none() : memory;
    }

    /**
     * The stored picture when every checkout's source fingerprint still matches. Empty when there
     * is nothing checked out, or any repository changed.
     */
    public Optional<ArchitectureBrief> surveyed(String clientId, List<Found> repositories, Path sandbox, String session) {
        List<Indexed> indexed = index(repositories, sandbox, session);
        if (indexed.isEmpty()) {
            return Optional.empty();
        }
        List<String> prefaces = new ArrayList<>();
        for (Indexed checkout : indexed) {
            Optional<ArchitectureRecord> stored = this.memory.active(checkout.url());
            if (stored.isEmpty() || !stored.get().fingerprint().equals(checkout.fingerprint())) {
                return Optional.empty();
            }
            prefaces.add(stored.get().preface());
        }
        return Optional.of(new ArchitectureBrief(String.join("\n\n", prefaces)));
    }

    /**
     * The index the survey model reads. Empty when nothing is checked out. A long index is cut;
     * the areas it cannot show are still stored and can be read one at a time.
     */
    public Optional<String> input(List<Found> repositories, Path sandbox, String session) {
        List<Indexed> indexed = index(repositories, sandbox, session);
        if (indexed.isEmpty()) {
            return Optional.empty();
        }
        StringBuilder text = new StringBuilder();
        for (Indexed checkout : indexed) {
            if (text.length() > 0) {
                text.append("\n\n");
            }
            text.append("Repository: ").append(checkout.url()).append('\n');
            text.append("Commit: ").append(checkout.reading().commit()).append('\n');
            text.append("Areas:\n");
            for (Planned area : checkout.areas()) {
                String line = "- " + area.id() + " " + area.sourceHash() + " " + area.line() + "\n";
                if (text.length() + line.length() > INPUT_LIMIT) {
                    text.append("Further areas are stored and can be read one at a time.\n");
                    return Optional.of(text.toString().strip());
                }
                text.append(line);
            }
            String readme = ArchitectureLayout.readme("", checkout.reading().markers());
            if (!readme.isBlank() && text.length() < INPUT_LIMIT) {
                String section = "Readme:\n" + readme.strip() + "\n";
                int room = INPUT_LIMIT - text.length();
                text.append(section.length() <= room ? section : section.substring(0, room));
            }
        }
        return Optional.of(text.toString().strip());
    }

    /** Pins {@code narrative} for each checkout and returns the picture later steps are shown. */
    public ArchitectureBrief accept(BoardView board, String clientId, List<Found> repositories, Path sandbox,
            String session, String narrative) {
        List<Indexed> indexed = index(repositories, sandbox, session);
        if (indexed.isEmpty()) {
            return new ArchitectureBrief(narrative == null ? "" : narrative);
        }
        String written = narrative == null ? "" : narrative.strip();
        List<String> prefaces = new ArrayList<>();
        for (Indexed checkout : indexed) {
            List<AreaBrief> briefs = matching(checkout);
            String understanding = ArchitectureLayout.understanding(written, briefs);
            ArchitectureRecord record = new ArchitectureRecord(checkout.url(), clientId, checkout.reading().commit(),
                    checkout.fingerprint(), understanding, written, checkout.areas().stream().map(Planned::area).toList());
            this.memory.pin(board, record);
            prefaces.add(record.preface());
        }
        return new ArchitectureBrief(String.join("\n\n", prefaces));
    }

    /**
     * The stored brief of {@code areaId} when its files are unchanged. A missing or changed area
     * is read from {@code checkout}, stored, and returned. An unknown id lists the areas.
     */
    public String area(BoardView board, Path checkout, String url, String areaId) {
        if (checkout == null || !Files.isDirectory(checkout)) {
            return "That repository is not checked out for this work.";
        }
        ArchitectureFiles.Reading reading = ArchitectureFiles.read(checkout);
        List<Planned> areas = ArchitectureLayout.areas(reading.files(), reading.markers());
        Planned found = areas.stream().filter(area -> area.id().equals(areaId)).findFirst().orElse(null);
        if (found == null) {
            return "There is no area " + areaId + ". Areas: "
                    + String.join(", ", areas.stream().map(Planned::id).toList());
        }
        String prefix = "root".equals(found.id()) ? "" : found.id() + "/";
        String excerpt = ArchitectureLayout.excerpt(ArchitectureLayout.marker(prefix, reading.markers()),
                ArchitectureLayout.readme(prefix, reading.markers()),
                found.files().stream().map(file -> file.typeName()).filter(name -> !name.isBlank()).toList());
        return this.memory.recall(board, url, areaId, found.sourceHash(), excerpt);
    }

    private List<AreaBrief> matching(Indexed checkout) {
        List<AreaBrief> briefs = new ArrayList<>();
        for (ArchitectureArea area : checkout.areas().stream().map(Planned::area).toList()) {
            this.memory.activeArea(checkout.url(), area.id())
                    .filter(stored -> stored.sourceHash().equals(area.sourceHash()))
                    .ifPresent(briefs::add);
        }
        return briefs;
    }

    private static List<Indexed> index(List<Found> repositories, Path sandbox, String session) {
        List<Indexed> indexed = new ArrayList<>();
        if (repositories == null || sandbox == null || session == null) {
            return indexed;
        }
        for (Found repository : repositories) {
            Path checkout = sandbox.resolve(session).resolve(repository.name());
            if (!Files.isDirectory(checkout)) {
                continue;
            }
            ArchitectureFiles.Reading reading = ArchitectureFiles.read(checkout);
            List<Planned> areas = ArchitectureLayout.areas(reading.files(), reading.markers());
            String fingerprint = ArchitectureLayout.fingerprint(reading.commit(),
                    areas.stream().map(Planned::area).toList());
            indexed.add(new Indexed(repository.url(), reading, areas, fingerprint));
        }
        return indexed;
    }

    private record Indexed(String url, ArchitectureFiles.Reading reading, List<Planned> areas, String fingerprint) {
    }
}
