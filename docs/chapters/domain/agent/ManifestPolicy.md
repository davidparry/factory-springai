# ManifestPolicy

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ManifestPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ManifestPolicy.java).

## The type

What an agent call's attempt keeps of the `MemoryPack` the call was given. `none()` is the default: the attempt is recorded as attempts always were. With `factory.memory.v2.manifests.enabled`, `onAttempt()` names the pack's manifest on the attempt's report, so the attempt record carries its digest and the manifest is written with it, in the `memory-packs` slice.

Annotations: `@FunctionalInterface`.

Public surface:

- `void record(AttemptReport report, MemoryPack pack)`: Puts on `report` what it keeps of the `pack` its call was given.
- `static ManifestPolicy none()`: The attempt keeps nothing of the pack.
- `static ManifestPolicy onAttempt()`: The attempt names the pack's manifest, replacing the one of an earlier call.

## Training

1. What is `ManifestPolicy` responsible for?
2. Which methods does `ManifestPolicy` expose?
3. Which project types use `ManifestPolicy`?

### Answers

1. What an agent call's attempt keeps of the `MemoryPack` the call was given.
2. `record`, `none`, `onAttempt`.
3. [MemoryComposer](MemoryComposer.md) and [MemoryPackConfig](../../config/MemoryPackConfig.md).
