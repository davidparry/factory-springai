package com.davidparry.factory.domain.agent;

/**
 * What an agent call's attempt keeps of the {@link MemoryPack} the call was given. {@link #none()} is
 * the default: the attempt is recorded as attempts always were. With
 * {@code factory.memory.v2.manifests.enabled}, {@link #onAttempt()} names the pack's manifest on the
 * attempt's report, so the attempt record carries its digest and the manifest is written with it, in
 * the {@code memory-packs} slice.
 */
@FunctionalInterface
public interface ManifestPolicy {

    /** Puts on {@code report} what it keeps of the {@code pack} its call was given. */
    void record(AttemptReport report, MemoryPack pack);

    /** The attempt keeps nothing of the pack. */
    static ManifestPolicy none() {
        return (report, pack) -> {
        };
    }

    /** The attempt names the pack's manifest, replacing the one of an earlier call. */
    static ManifestPolicy onAttempt() {
        return (report, pack) -> report.pack(pack.manifest());
    }
}
