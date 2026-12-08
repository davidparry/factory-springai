# CatalogDraft

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/CatalogDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/CatalogDraft.java).

## The type

Structured output of the requirements catalog agent: the acceptance criteria it wrote into the checkout's `requirements/requirements.json`.

Public surface:

- `CatalogDraft(List<Criterion> criteria)`
- `List<String> lines()`: One line per criterion, `AC-1: ...`, in draft order.

Nested record `CatalogDraft.Criterion`: One acceptance criterion as the catalog records it.

- `Criterion(String id, String text)`

## Training

1. What is `CatalogDraft` responsible for?
2. Which methods does `CatalogDraft` expose?
3. What does the test `aDraftWithoutCriteriaHasNoLines` cover?

### Answers

1. Structured output of the requirements catalog agent: the acceptance criteria it wrote into the checkout's `requirements/requirements.json`.
2. `lines`.
3. `aDraftWithoutCriteriaHasNoLines` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/CatalogDraftTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/CatalogDraftTest.java) is the first test of `CatalogDraft`. It exercises the behavior named by that method: a draft without criteria has no lines. Other tests in that file: `theDraftKeepsItsOwnCopyOfTheCriteria`, `aCriterionWithoutAnIdIsNumberedWhereItSits`, `aCriterionWithoutTextKeepsItsIdAndSaysNothing`.
