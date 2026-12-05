# ContextRequest

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextRequest.java).

## The type

Everything the `ContextPlanner` needs to build one prompt: the task, the memory reads and the board they draw on, extra candidates, the model's context budget, and what an earlier attempt chose and why it failed.

Public surface:

- `ContextRequest(AgentId agent, String task, List<MemoryRead> reads, MemoryStore memory, WorkId work, ContextBudget budget, List<ContextCandidate> extra, boolean boardTools, ContextSelection prior, String priorFingerprint, String retryNote)`
- `static ContextRequest of(AgentId agent, String task, List<MemoryRead> reads, MemoryStore memory, WorkId work, ContextBudget budget)`: A request with no extra candidates, no board tools and no earlier attempt.
- `ContextRequest withExtra(List<ContextCandidate> extra)`
- `ContextRequest withBoardTools(boolean boardTools)`
- `ContextRequest withPrior(ContextSelection prior, String fingerprint)`
- `ContextRequest withRetryNote(String note)`
- `String closing()`: What closes the prompt: the task, then the retry note if there is one.

## Training

1. What is `ContextRequest` responsible for?
2. Which methods does `ContextRequest` expose?
3. What does the test `aRequestWithoutReadsOrExtraCandidatesHasNone` cover?

### Answers

1. Everything the `ContextPlanner` needs to build one prompt: the task, the memory reads and the board they draw on, extra candidates, the model's context budget, and what an earlier attempt chose and why it failed.
2. `of`, `withExtra`, `withBoardTools`, `withPrior`, `withRetryNote`, `closing`.
3. `aRequestWithoutReadsOrExtraCandidatesHasNone` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextRequestTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextRequestTest.java) is the first test of `ContextRequest`. It exercises the behavior named by that method: a request without reads or extra candidates has none. Other tests in that file: `aBlankRetryNoteIsNoneAndANoteClosesThePromptTrimmed`.
