package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.MemoryPackManifest.Omission;
import com.davidparry.factory.domain.memory.TextDigest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class MemoryPackManifestTest {

    private static final List<Omission> CUT = List.of(new Omission("e1", OmissionReason.CONTEXT_BUDGET));

    /** The digest is of the manifest's canonical form, so the same choices always give the same digest. */
    @Test
    void theDigestIsOfEveryChoiceInItsCanonicalForm() {
        MemoryPackManifest manifest = MemoryPackManifest.of(7, 4, "revision", List.of("e2", "p9"), CUT, 500, 120);

        assertThat(manifest.digest()).isEqualTo(TextDigest.sha256(
                "head:7|generation:4|profile:revision|budget:500|memory:120|selected:e2|selected:p9"
                        + "|omitted:e1:context-budget"));
        assertThat(MemoryPackManifest.of(7, 4, "revision", List.of("e2", "p9"), CUT, 500, 120)).isEqualTo(manifest);
        assertThat(MemoryPackManifest.of(0, 0, null, List.of(), List.of(), 10, 0).digest())
                .isEqualTo(TextDigest.sha256("head:0|generation:0|profile:|budget:10|memory:0"));
    }

    @Test
    void everyChoiceChangesTheDigest() {
        MemoryPackManifest manifest = MemoryPackManifest.of(7, 4, "revision", List.of("e2"), CUT, 500, 120);

        assertThat(List.of(
                MemoryPackManifest.of(8, 4, "revision", List.of("e2"), CUT, 500, 120),
                MemoryPackManifest.of(7, 5, "revision", List.of("e2"), CUT, 500, 120),
                MemoryPackManifest.of(7, 4, null, List.of("e2"), CUT, 500, 120),
                MemoryPackManifest.of(7, 4, "revision", List.of("e3"), CUT, 500, 120),
                MemoryPackManifest.of(7, 4, "revision", List.of("e2"),
                        List.of(new Omission("e1", OmissionReason.REPEATS_MEMORY)), 500, 120),
                MemoryPackManifest.of(7, 4, "revision", List.of("e2"), CUT, 501, 120),
                MemoryPackManifest.of(7, 4, "revision", List.of("e2"), CUT, 500, 121)))
                .extracting(MemoryPackManifest::digest)
                .doesNotContain(manifest.digest())
                .doesNotHaveDuplicates();
    }

    @Test
    void anOmissionNeedsAnIdAndAReasonAndAManifestItsDigest() {
        assertThatNullPointerException().isThrownBy(() -> new Omission(null, OmissionReason.RETIRED)).withMessage("id");
        assertThatNullPointerException().isThrownBy(() -> new Omission("e1", null)).withMessage("reason");
        assertThatNullPointerException()
                .isThrownBy(() -> new MemoryPackManifest(0, 0, null, List.of(), List.of(), 0, 0, null))
                .withMessage("digest");
    }

    @Test
    void eachReasonHasALowercaseDashedCode() {
        assertThat(List.of(OmissionReason.values())).extracting(OmissionReason::code).containsExactly("out-of-scope",
                "retired", "effect-not-permitted", "other-contract", "repeats-task", "repeats-memory", "shadow",
                "context-budget");
    }
}
