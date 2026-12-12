# ArchitectureMemory

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ArchitectureMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ArchitectureMemory.java).

## The type

The long-term picture of a repository. The rollup's subject is `architecture:<url>` and an area's is `architecture:<url>#<areaId>`, both pinned semantic propositions on the application context. A later statement on the same subject supersedes the active one. An area whose source hash still matches is returned as stored. A changed area is written again, and the rollup's understanding hash is rewritten over the narrative and every stored brief.

Public surface:

- `ArchitectureMemory(PropositionRepository propositions, AdmissionGates gates, ContextLocks locks, Clock clock)`
- `static ArchitectureMemory none()`: A pass that does not record an architecture.
- `Optional<ArchitectureRecord> active(String url)`: The active rollup of `url`, or empty when none is stored.
- `Optional<AreaBrief> activeArea(String url, String areaId)`: The active brief of one area, or empty when none is stored.
- `void pin(BoardView board, ArchitectureRecord record)`: Records `record`, superseding an active rollup of the same repository.
- `String recall(BoardView board, String url, String areaId, String sourceHash, String excerpt)`: The brief of `areaId` when its source hash still matches `sourceHash`.

## Training

1. What is `ArchitectureMemory` responsible for?
2. Which methods does `ArchitectureMemory` expose?
3. What does the test `theSameFingerprintIsReusedAndAChangedAreaIsTheOnlyBriefRewritten` cover?

### Answers

1. The long-term picture of a repository.
2. `none`, `active`, `activeArea`, `pin`, `recall`.
3. `theSameFingerprintIsReusedAndAChangedAreaIsTheOnlyBriefRewritten` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ArchitectureMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ArchitectureMemoryTest.java) is the first test of `ArchitectureMemory`. It exercises the behavior named by that method: the same fingerprint is reused and a changed area is the only brief rewritten. Other tests in that file: `aPassWithoutMemoryReturnsTheExcerptAndStoresNothing`, `aChangedAreaRewritesTheUnderstandingFromTheBriefsThatStillMatch`, `aBoardWithNoRequirementsPinsAtTheFirstSequence`.
