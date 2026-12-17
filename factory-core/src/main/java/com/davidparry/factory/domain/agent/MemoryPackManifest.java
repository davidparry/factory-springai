package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.TextDigest;

/**
 * How one call's memory was chosen: the board head and session generation it was read at, the
 * profile revision it was composed under, what was selected, what was left out and why, the room
 * memory had and took, and a digest of all of it, which the attempt record keeps.
 *
 * @param sessionGeneration the board sequence of the newest session projection read, 0 when none was
 * @param profileRevision the revision of the agent's profile, or {@code null} when it has no rules
 * @param budgetTokens the tokens memory could take after the system prompt, the task and the reserve
 * @param memoryTokens the tokens the selected memory took, with its headings and the omitted-memory note
 */
public record MemoryPackManifest(long boardHead, long sessionGeneration, String profileRevision,
        List<String> selected, List<Omission> omitted, int budgetTokens, int memoryTokens, String digest) {

    public MemoryPackManifest {
        selected = List.copyOf(selected);
        omitted = List.copyOf(omitted);
        Objects.requireNonNull(digest, "digest");
    }

    /** The manifest of these choices, with the digest of their canonical form. */
    public static MemoryPackManifest of(long boardHead, long sessionGeneration, String profileRevision,
            List<String> selected, List<Omission> omitted, int budgetTokens, int memoryTokens) {
        StringBuilder canonical = new StringBuilder()
                .append("head:").append(boardHead)
                .append("|generation:").append(sessionGeneration)
                .append("|profile:").append(profileRevision == null ? "" : profileRevision)
                .append("|budget:").append(budgetTokens)
                .append("|memory:").append(memoryTokens);
        selected.forEach(id -> canonical.append("|selected:").append(id));
        omitted.forEach(omission -> canonical.append("|omitted:").append(omission.id()).append(':')
                .append(omission.reason().code()));
        return new MemoryPackManifest(boardHead, sessionGeneration, profileRevision, selected, omitted, budgetTokens,
                memoryTokens, TextDigest.sha256(canonical.toString()));
    }

    /** A memory a source offered that the prompt does not hold, and why. */
    public record Omission(String id, OmissionReason reason) {

        public Omission {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(reason, "reason");
        }
    }
}
