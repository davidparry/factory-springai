# MemoryRollout

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryRollout.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryRollout.java).

## The type

Which agents' prompts hold what their packs' staged blocks offer: the agents named in `factory.memory.v2.compose.agents`. Every other agent's call still asks a staged block's source, and its manifest names each memory the block offered as `OmissionReason.SHADOW`, so the pack an agent would get is on record before its prompt changes, and taking an agent off the list gives it back the prompt it had.

Public surface:

- `MemoryRollout(Set<AgentId> agents)`
- `static MemoryRollout none()`: No agent's prompt holds staged memory.
- `boolean live(AgentId agent)`: Whether `agent`'s prompts hold what its pack's staged blocks offer.

## Training

1. What is `MemoryRollout` responsible for?
2. Which methods does `MemoryRollout` expose?
3. Which project types use `MemoryRollout`?

### Answers

1. Which agents' prompts hold what their packs' staged blocks offer: the agents named in `factory.memory.v2.compose.agents`.
2. `none`, `live`.
3. [MemoryComposer](MemoryComposer.md) and [MemoryPackConfig](../../config/MemoryPackConfig.md).
