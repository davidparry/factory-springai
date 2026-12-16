# SpecMemory

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/SpecMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/SpecMemory.java).

## The type

The long-term record of a checkout's spec catalog. The subject is `spec:<repository>` on the application context. A later acceptance of the same subject supersedes the active record, and the superseded one stays stored. When the files on disk, the root and every file it includes, no longer match the active content hash, the catalog step asks instead of writing.

Public surface:

- `SpecMemory(PropositionRepository propositions, AdmissionGates gates, ContextLocks locks, Clock clock)`
- `static SpecMemory none()`: A pass that does not record a spec.
- `Optional<String> drift(String repository, Path catalog)`: The clarification to ask when `catalog` differs from the active record.
- `void pin(BoardView board, Path checkout, String remote, String repository)`: Records `checkout`'s catalog when the file is there: its content hash, the local branch `factory/<session>`, the next version, and the commit hash.

## Training

1. What is `SpecMemory` responsible for?
2. Which methods does `SpecMemory` expose?
3. What does the test `aValidCatalogPinsTheHashBranchVersionAndCommitAndASecondAcceptanceSupersedesIt` cover?

### Answers

1. The long-term record of a checkout's spec catalog.
2. `none`, `drift`, `pin`.
3. `aValidCatalogPinsTheHashBranchVersionAndCommitAndASecondAcceptanceSupersedesIt` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/SpecMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/SpecMemoryTest.java) is the first test of `SpecMemory`. It exercises the behavior named by that method: a valid catalog pins the hash branch version and commit and a second acceptance supersedes it. Other tests in that file: `aSplitCatalogIsPinnedOverEveryFileSoAChangeToAnIncludedFileIsDrift`, `aMissingFileAndAPassWithoutMemoryDoNotWrite`, `aCatalogFileThatCannotBeReadIsNotMeasuredForDrift`.
