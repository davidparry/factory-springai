# EpisodesReference

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/EpisodesReference.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/EpisodesReference.java).

## The type

A pack's `episodes` block: the agent may be shown what earlier steps like its own did and how they ended, at most `limit` of them. A pack without the block is shown none.

Public surface:

- `EpisodesReference(int limit, boolean staged)`
- `int DEFAULT_LIMIT = 3`: How many episodes a block that sets no limit allows.
- `EpisodesReference(int limit)`: A block every agent's prompt reads as soon as its pack declares it.

## Training

1. What is `EpisodesReference` responsible for?
2. How is a `EpisodesReference` constructed?
3. What does the test `anAgentIsShownAtLeastOneEpisode` cover?

### Answers

1. A pack's `episodes` block: the agent may be shown what earlier steps like its own did and how they ended, at most `limit` of them.
2. `EpisodesReference(int limit, boolean staged)`
3. `anAgentIsShownAtLeastOneEpisode` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/EpisodesReferenceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/EpisodesReferenceTest.java) is the first test of `EpisodesReference`. It exercises the behavior named by that method: an agent is shown at least one episode.
