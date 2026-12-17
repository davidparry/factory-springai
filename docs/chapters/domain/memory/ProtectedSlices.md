# ProtectedSlices

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ProtectedSlices.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ProtectedSlices.java).

## The type

What each board slice holds, which decides whether a prompt may read a projection of it in place of its entries. Execution control is what a run resumes, routes and is governed from; required task evidence is what a step's answer has to rest on, word for word; advisory memory helps a step and may be projected. Only an advisory slice may be compacted or projected. A slice not listed here, such as one a new pack names, counts as required task evidence until it is listed.

Public surface:

- `static Category categoryOf(MemoryId slice)`: What `slice` holds; required task evidence for a slice not listed.
- `static boolean projectable(MemoryId slice)`: Whether a projection may stand in for `slice`'s entries: only an advisory slice's may.
- `static Set<MemoryId> listed()`: The slices given a category here; every other slice is required task evidence.

Nested enum `ProtectedSlices.Category`: What a slice holds, from the most protected.

- `EXECUTION_CONTROL`
- `REQUIRED_TASK_EVIDENCE`
- `ADVISORY`

## Training

1. What is `ProtectedSlices` responsible for?
2. Which methods does `ProtectedSlices` expose?
3. What does the test `everySliceTheFactoryNamesHasACategory` cover?

### Answers

1. What each board slice holds, which decides whether a prompt may read a projection of it in place of its entries.
2. `categoryOf`, `projectable`, `listed`.
3. `everySliceTheFactoryNamesHasACategory` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/ProtectedSlicesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/ProtectedSlicesTest.java) is the first test of `ProtectedSlices`. It exercises the behavior named by that method: every slice the factory names has a category. Other tests in that file: `onlyThePriorAnswersAreAdvisory`, `whatARunResumesRoutesAndIsGovernedFromIsExecutionControl`, `aSliceNoOneListedCountsAsRequiredEvidence`.
