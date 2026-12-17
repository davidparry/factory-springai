# ContextRequest

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextRequest.java).

## The type

Everything the `ContextPlanner` needs to build one prompt: the task, the memory candidates the `MemoryComposer` gathered, the model's context budget, and what an earlier attempt chose and why it failed.

Public surface:

- `ContextRequest(AgentId agent, String task, List<ContextCandidate> candidates, ContextBudget budget, boolean boardTools, ContextSelection prior, String priorFingerprint, String retryNote, String profileRevision, long sessionGeneration)`
- `static ContextRequest of(AgentId agent, String task, List<ContextCandidate> candidates, ContextBudget budget)`: A request with no board tools, no earlier attempt, no profile and no projection.
- `ContextRequest withMemory(List<ContextCandidate> candidates, String profileRevision, long sessionGeneration)`: These candidates, read at `sessionGeneration` for an agent with profile `profileRevision`.
- `ContextRequest withBoardTools(boolean boardTools)`
- `ContextRequest withPrior(ContextSelection prior, String fingerprint)`
- `ContextRequest withRetryNote(String note)`
- `String closing()`: What closes the prompt: the task, then the retry note if there is one.

## Training

1. What is `ContextRequest` responsible for?
2. Which methods does `ContextRequest` expose?
3. What does the test `eachWitherKeepsWhatTheOthersSet` cover?

### Answers

1. Everything the `ContextPlanner` needs to build one prompt: the task, the memory candidates the `MemoryComposer` gathered, the model's context budget, and what an earlier attempt chose and why it failed.
2. `of`, `withMemory`, `withBoardTools`, `withPrior`, `withRetryNote`, `closing`.
3. `eachWitherKeepsWhatTheOthersSet` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextRequestTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextRequestTest.java): Each wither changes its own part and keeps the rest, so a frame can be given its memory last. Other tests in that file: `aRequestWithoutCandidatesHasNoneAndNoProfileOrProjection`, `aBlankRetryNoteIsNoneAndANoteClosesThePromptTrimmed`, `aSessionGenerationIsABoardSequence`.
