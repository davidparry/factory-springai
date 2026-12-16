# CatalogDraft

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/CatalogDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/CatalogDraft.java).

## The type

Structured output of the requirements catalog agent. Each criterion is one business requirement. The catalog step has each checkout's spec server write them under the ask it recorded the request as, unless the agent wrote under that ask itself. Each overlap is a behavior of the request that a requirement already in the catalog states, or states with a different outcome. It is not written; a person decides it.

Public surface:

- `CatalogDraft(List<Criterion> criteria, List<Overlap> overlaps)`
- `CatalogDraft(List<Criterion> criteria)`: A draft that repeats and contradicts nothing in the catalog.
- `List<String> lines()`: One line per criterion, `AC-1: ...`, in draft order.
- `List<String> ids()`: The id each criterion is posted under, in draft order: the one it names, or `AC-n` by its position when it names none.

Nested record `CatalogDraft.Criterion`: One acceptance criterion as the catalog records it.

- `Criterion(String id, String text)`
- `boolean numbered()`: Whether this criterion names no id, so its position numbers it.

Nested record `CatalogDraft.Overlap`: A behavior of the request that collides with a requirement already in the catalog: that requirement's id, whether the request repeats or contradicts it, what the request says, and the requirement's title and file as the catalog holds them.

- `Overlap(String requirement, Kind kind, String request, String title, String file)`

Nested enum `CatalogDraft.Kind`: A duplicate states what the requirement already states; a conflict gives another outcome for the same situation.

- `DUPLICATE`
- `CONFLICT`

## Training

1. What is `CatalogDraft` responsible for?
2. Which methods does `CatalogDraft` expose?
3. What does the test `aDraftWithoutCriteriaHasNoLines` cover?

### Answers

1. Structured output of the requirements catalog agent.
2. `lines`, `ids`.
3. `aDraftWithoutCriteriaHasNoLines` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/CatalogDraftTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/CatalogDraftTest.java) is the first test of `CatalogDraft`. It exercises the behavior named by that method: a draft without criteria has no lines. Other tests in that file: `theDraftKeepsItsOwnCopyOfTheOverlaps`, `theDraftKeepsItsOwnCopyOfTheCriteria`, `aCriterionWithoutAnIdIsNumberedWhereItSits`, `aCriterionWithoutTextKeepsItsIdAndSaysNothing`.
