# ProjectMemory

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ProjectMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ProjectMemory.java).

## The type

The long-term record of how a repository builds and tests: one pinned semantic proposition per repository on the application context, with the subject `toolchain:<url>`, holding the facts the spec server's `project_inspect` read and the fingerprint of the build files they were read from. Facts that read the same as the active record are not stored again; a changed build file, as after the setup step adds Cucumber, changes the fingerprint, and the new record supersedes the active one. Two repositories whose facts read almost alike can contradict each other's record under the admission policy's similar-question rule; the steps work from the facts each run reads onto the board, so the record only informs later prompts.

Public surface:

- `ProjectMemory(PropositionRepository propositions, MemoryAdmissionService admissions, Clock clock)`
- `static ProjectMemory none()`: A pass that does not record a toolchain.
- `static String subject(String url)`: The subject the toolchain of `url` is stored under.
- `Optional<String> active(String url)`: The active record of `url`, or empty when none is stored.
- `boolean remember(BoardView board, String url, ProjectFacts.Checkout checkout)`: Records the facts of `checkout` for `url`, unless the active record already reads the same.

## Training

1. What is `ProjectMemory` responsible for?
2. Which methods does `ProjectMemory` expose?
3. What does the test `theFactsArePinnedOnceAndAChangedBuildSupersedesThem` cover?

### Answers

1. The long-term record of how a repository builds and tests: one pinned semantic proposition per repository on the application context, with the subject `toolchain:<url>`, holding the facts the spec server's `project_inspect` read and the fingerprint of the build files they were read from.
2. `none`, `subject`, `active`, `remember`.
3. `theFactsArePinnedOnceAndAChangedBuildSupersedesThem` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ProjectMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ProjectMemoryTest.java) is the first test of `ProjectMemory`. It exercises the behavior named by that method: the facts are pinned once and a changed build supersedes them. Other tests in that file: `noMemoryOrNoUrlStoresNothing`, `aBoardWithNoFactsYetPinsAtTheFirstSequence`.
