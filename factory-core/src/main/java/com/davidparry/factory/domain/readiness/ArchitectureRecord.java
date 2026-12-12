package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The long-term picture of one repository: who asked, the commit and source fingerprint it was
 * read from, the hash of the narrative plus every stored area brief, the narrative, and the area
 * index. The subject is {@code architecture:<url>}. The text is the fields, one area a line, then
 * {@code ---}, then the narrative.
 */
public record ArchitectureRecord(String url, String clientId, String commit, String fingerprint,
        String understandingHash, String narrative, List<ArchitectureArea> areas) {

    public ArchitectureRecord {
        Objects.requireNonNull(url, "url");
        clientId = clientId == null ? "" : clientId;
        Objects.requireNonNull(commit, "commit");
        Objects.requireNonNull(fingerprint, "fingerprint");
        Objects.requireNonNull(understandingHash, "understandingHash");
        narrative = narrative == null ? "" : narrative;
        areas = areas == null ? List.of() : List.copyOf(areas);
    }

    /** The subject of this repository's rollup. */
    public static String subject(String url) {
        return "architecture:" + Objects.requireNonNull(url, "url");
    }

    /** The subject of one area of {@code url}. */
    public static String subject(String url, String areaId) {
        return subject(url) + "#" + Objects.requireNonNull(areaId, "areaId");
    }

    /**
     * What a later agent is shown: the repository, both hashes, the area index, and the narrative.
     * Empty when there is no narrative and no area.
     */
    public String preface() {
        StringBuilder text = new StringBuilder();
        text.append("Architecture of ").append(this.url).append('\n');
        if (!this.clientId.isBlank()) {
            text.append("client: ").append(this.clientId).append('\n');
        }
        text.append("commit: ").append(this.commit).append('\n');
        text.append("source-fingerprint: ").append(this.fingerprint).append('\n');
        text.append("understanding-hash: ").append(this.understandingHash).append('\n');
        if (!this.areas.isEmpty()) {
            text.append("Areas:\n");
            for (ArchitectureArea area : this.areas) {
                text.append("- ").append(area.id()).append(' ').append(area.sourceHash()).append(' ')
                        .append(area.line()).append('\n');
            }
        }
        if (!this.narrative.isBlank()) {
            text.append(this.narrative.strip()).append('\n');
        }
        return text.toString().strip();
    }

    /** The proposition text. */
    public String text() {
        StringBuilder body = new StringBuilder();
        body.append("url: ").append(this.url).append('\n');
        body.append("client: ").append(this.clientId).append('\n');
        body.append("commit: ").append(this.commit).append('\n');
        body.append("source-fingerprint: ").append(this.fingerprint).append('\n');
        body.append("understanding-hash: ").append(this.understandingHash).append('\n');
        for (ArchitectureArea area : this.areas) {
            body.append("area: ").append(area.id()).append('\t').append(area.sourceHash()).append('\t')
                    .append(area.line()).append('\n');
        }
        body.append("---\n").append(this.narrative);
        return body.toString();
    }

    /** The record {@link #text()} wrote. A missing field is refused. */
    public static ArchitectureRecord parse(String text) {
        int split = text.indexOf("\n---\n");
        if (split < 0) {
            throw new IllegalArgumentException("An architecture record needs a --- line before its narrative");
        }
        Map<String, String> fields = new LinkedHashMap<>();
        List<ArchitectureArea> areas = new ArrayList<>();
        for (String line : text.substring(0, split).split("\n")) {
            if (line.startsWith("area:")) {
                areas.add(area(line.substring("area:".length()).strip()));
                continue;
            }
            int colon = line.indexOf(':');
            if (colon > 0) {
                fields.put(line.substring(0, colon).strip(), line.substring(colon + 1).strip());
            }
        }
        for (String key : List.of("url", "commit", "source-fingerprint", "understanding-hash")) {
            if (!fields.containsKey(key) || fields.get(key).isBlank()) {
                throw new IllegalArgumentException("An architecture record needs " + key);
            }
        }
        return new ArchitectureRecord(fields.get("url"), fields.getOrDefault("client", ""), fields.get("commit"),
                fields.get("source-fingerprint"), fields.get("understanding-hash"),
                text.substring(split + "\n---\n".length()), areas);
    }

    private static ArchitectureArea area(String line) {
        String[] parts = line.split("\t", 3);
        if (parts.length != 3) {
            throw new IllegalArgumentException("An area line needs an id, a source hash and a description");
        }
        return new ArchitectureArea(parts[0], parts[2], parts[1]);
    }
}
