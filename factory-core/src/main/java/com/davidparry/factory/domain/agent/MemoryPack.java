package com.davidparry.factory.domain.agent;

import java.util.Objects;

/** The prompt one call is given, and the manifest of how its memory was chosen. */
public record MemoryPack(ContextPlan plan, MemoryPackManifest manifest) {

    public MemoryPack {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(manifest, "manifest");
    }
}
