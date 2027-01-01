# package-info

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/package-info.java).

## The type

Whether the requirements are ready to design from, and the picture of the repository they are designed against. `ArchitectureRecord` is that picture: the area index, the source fingerprint, and the understanding hash. `ArchitectureBrief` is what later steps read, and `ArchitectureBriefGuard` fails a survey that wrote no narrative. `ArchitectureLayout` splits a large checkout into areas, and `AreaBrief` is one area stored so a later step can read it on its own. The readiness agent returns a `ReadinessVerdict` on a `RequirementsDocument`; `ReadinessGuard` downgrades READY without a cited acceptance criterion, and `DecisionProposer` turns the newest verdict into a long-term proposition that fades. `RequirementsProposer` keeps a READY verdict's requirements as a pinned fact, and `RequirementsCatalog` is the file the next stage reads. `CatalogGuard` fails a `CatalogDraft` with no criterion, a criterion with no text or with a scenario that lacks a given, a when or a then, a scenario stated twice, an id two criteria share, or a number the requirements already give other text. `GoldenCase` is one of the saved cases a test checks verdicts against, and the running factory replays them as its canary on every profile but `local`. `SessionRepositories` is the run's checkouts, which the testing steps work in too.

Types in this package:

- [ArchitectureArea](ArchitectureArea.md)
- [ArchitectureBrief](ArchitectureBrief.md)
- [ArchitectureBriefGuard](ArchitectureBriefGuard.md)
- [ArchitectureLayout](ArchitectureLayout.md)
- [ArchitectureRecord](ArchitectureRecord.md)
- [ArchitectureSurvey](ArchitectureSurvey.md)
- [AreaBrief](AreaBrief.md)
- [CatalogDraft](CatalogDraft.md)
- [CatalogGuard](CatalogGuard.md)
- [CatalogSessions](CatalogSessions.md)
- [CriteriaConflicts](CriteriaConflicts.md)
- [DecisionProposer](DecisionProposer.md)
- [DeliverySessions](DeliverySessions.md)
- [DesignQuestions](DesignQuestions.md)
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
- [SourceFile](SourceFile.md)
- [SpecCheckpoint](SpecCheckpoint.md)
- [SpecDocument](SpecDocument.md)

## Training

1. What is the package `com.davidparry.factory.domain.readiness` for?
2. Which types does it hold?

### Answers

1. Whether the requirements are ready to design from, and the picture of the repository they are designed against.
2. `ArchitectureArea`, `ArchitectureBrief`, `ArchitectureBriefGuard`, `ArchitectureLayout`, `ArchitectureRecord`, `ArchitectureSurvey`, `AreaBrief`, `CatalogDraft`, `CatalogGuard`, `CatalogSessions`, `CriteriaConflicts`, `DecisionProposer`, `DeliverySessions`, `DesignQuestions`, `GoldenCase`, `OpenQuestions`, `ProjectCatalog`, `ReadinessGuard`, `ReadinessStatus`, `ReadinessVerdict`, `RepositoryUrls`, `RequirementsCatalog`, `RequirementsDocument`, `RequirementsOutcome`, `RequirementsProposer`, `SessionRepositories`, `SourceFile`, `SpecCheckpoint`, `SpecDocument`.
