# MemoryId

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryId.java).

## The type

Named slice of memory an agent pack may draw from or write to.

Public surface:

- `MemoryId(String value)`
- `MemoryId REQUIREMENTS = new MemoryId("requirements")`
- `MemoryId PRIOR_QA = new MemoryId("prior-qa")`
- `MemoryId DECISIONS = new MemoryId("decisions")`
- `MemoryId ATTEMPTS = new MemoryId("attempts")`: One entry per attempt at a step, written by the runtime rather than by a pack.
- `MemoryId RUN_STATUS = new MemoryId("run-status")`: The run's status; the newest entry wins.
- `MemoryId GOVERNANCE = new MemoryId("governance")`: Who owns the run and its risk tier.
- `MemoryId HUMAN_REQUESTS = new MemoryId("human-requests")`: What the run asked a person, and the link each request is answered through.
- `MemoryId HUMAN_DECISIONS = new MemoryId("human-decisions")`: What a person decided on each request, written by the person's answer.
- `String toString()`

## Training

1. What is `MemoryId` responsible for?
2. Which methods does `MemoryId` expose?
3. Which project types use `MemoryId`?

### Answers

1. Named slice of memory an agent pack may draw from or write to.
2. `toString`.
3. [AdminController](../../admin/AdminController.md), [AgentPack](../agent/AgentPack.md), [AgentSpec](../agent/AgentSpec.md), [AnswerProposer](../longterm/AnswerProposer.md), [BoardCompactor](BoardCompactor.md), [BoardEventsContract](../../contract/BoardEventsContract.md), [BoardTools](../../adapter/agent/BoardTools.md), [BoardView](BoardView.md) and 31 more.
