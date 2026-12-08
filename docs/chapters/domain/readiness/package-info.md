# package-info

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/package-info.java).

## The type

Whether the requirements are ready to design from. The readiness agent returns a `ReadinessVerdict` on a `RequirementsDocument`; `ReadinessGuard` downgrades READY without a cited acceptance criterion, and `DecisionProposer` turns the newest verdict into a long-term proposition that fades. `RequirementsProposer` keeps a READY verdict's requirements as a pinned fact, and `RequirementsCatalog` is the file the next stage reads. `GoldenCase` is one of the saved cases a test checks verdicts against; the running factory never reads them.

Types in this package:

- [CatalogDraft](CatalogDraft.md)
- [CriteriaConflicts](CriteriaConflicts.md)
- [DecisionProposer](DecisionProposer.md)
- [GoldenCase](GoldenCase.md)
- [OpenQuestions](OpenQuestions.md)
- [ProjectCatalog](ProjectCatalog.md)
- [ReadinessGuard](ReadinessGuard.md)
- [ReadinessStatus](ReadinessStatus.md)
- [ReadinessVerdict](ReadinessVerdict.md)
- [RepositoryUrls](RepositoryUrls.md)
- [RequirementsCatalog](RequirementsCatalog.md)
- [RequirementsDocument](RequirementsDocument.md)
- [RequirementsOutcome](RequirementsOutcome.md)
- [RequirementsProposer](RequirementsProposer.md)
- [SessionRepositories](SessionRepositories.md)
- [SpecCheckpoint](SpecCheckpoint.md)
- [SpecDocument](SpecDocument.md)

## Training

1. What is the package `com.davidparry.factory.domain.readiness` for?
2. Which types does it hold?

### Answers

1. Whether the requirements are ready to design from.
2. `CatalogDraft`, `CriteriaConflicts`, `DecisionProposer`, `GoldenCase`, `OpenQuestions`, `ProjectCatalog`, `ReadinessGuard`, `ReadinessStatus`, `ReadinessVerdict`, `RepositoryUrls`, `RequirementsCatalog`, `RequirementsDocument`, `RequirementsOutcome`, `RequirementsProposer`, `SessionRepositories`, `SpecCheckpoint`, `SpecDocument`.
