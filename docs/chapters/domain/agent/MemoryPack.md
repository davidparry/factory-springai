# MemoryPack

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryPack.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryPack.java).

## The type

The prompt one call is given, and the manifest of how its memory was chosen.

Public surface:

- `MemoryPack(ContextPlan plan, MemoryPackManifest manifest)`

## Training

1. What is `MemoryPack` responsible for?
2. How is a `MemoryPack` constructed?
3. Which project types use `MemoryPack`?

### Answers

1. The prompt one call is given, and the manifest of how its memory was chosen.
2. `MemoryPack(ContextPlan plan, MemoryPackManifest manifest)`
3. [AgentRequests](../../adapter/agent/AgentRequests.md), [ManifestPolicy](ManifestPolicy.md), [MemoryComposer](MemoryComposer.md) and [ModelFailover](../../adapter/agent/ModelFailover.md).
