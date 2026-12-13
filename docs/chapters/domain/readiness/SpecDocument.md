# SpecDocument

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/SpecDocument.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/SpecDocument.java).

## The type

The requirements catalog a checkout holds at `requirements/requirements.json`. The shape is the one the spec harness writes: a project, a description, and requirements that are either an ask (the person's request, kept verbatim) or one actionable business requirement derived from it. Each derived requirement is one behavior, small enough to implement and to review. The methods here are the deterministic half of that loop. The model supplies the wording, and it uses the architecture overview and the existing design to keep a behavior that belongs on this project. These methods number the ids, link a child to its ask, and report the same structural and wording findings the harness reports, so the model can reword and ask again.

Public surface:

- `static SpecDocument load(Path catalog, String project)`: The catalog at `catalog`, or an empty one when the file is not there yet.
- `void store(Path catalog)`: Writes this catalog.
- `boolean changed()`
- `void capture(String request, List<CatalogDraft.Criterion> criteria)`: Writes `criteria` as business requirements when this catalog has none yet.
- `String ask(String request)`: Records the person's request as an ask.
- `String create(String title, String story, String criteria)`: Adds one actionable requirement under the latest ask.
- `List<String> addTechnical(List<Addition> additions)`: Adds technical requirements under the latest ask.
- `String reword(String id, String title, String story, String criteria)`: Replaces the wording of one requirement.
- `String validate()`: Structural findings, or `valid`.
- `String refine(String id)`: Wording findings for one requirement, or `clean`.
- `String decide()`: Marks the latest ask complete once every derived requirement is present and the catalog is valid.
- `String list()`: One line per requirement: id, kind, status, title.

Nested record `SpecDocument.Addition`: One technical requirement the design step adds to the catalog.

- `Addition(String title, String story, String given, String when, String then)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SpecDocument uses `JsonNode` in this file.

## Training

1. What is `SpecDocument` responsible for?
2. Which methods does `SpecDocument` expose?
3. What does the test `anAskIsSplitIntoACleanRequirementAndASecondPassChangesNothing` cover?

### Answers

1. The requirements catalog a checkout holds at `requirements/requirements.json`.
2. `load`, `store`, `changed`, `capture`, `ask`, `create`, `addTechnical`, `reword`, `validate`, `refine`, `decide`, `list`.
3. `anAskIsSplitIntoACleanRequirementAndASecondPassChangesNothing` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/SpecDocumentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/SpecDocumentTest.java) is the first test of `SpecDocument`. It exercises the behavior named by that method: an ask is split into a clean requirement and a second pass changes nothing. Other tests in that file: `theArchitecturePictureStaysOutOfTheAskAndEachBehaviorStandsAlone`, `aCatalogReplyIsSavedAsBusinessRequirements`, `aTechnicalDesignAddsRequirementsTheBusinessCatalogDidNotHave`, `aDesignChoiceIsSentBackToBeRewordedAsBusinessBehavior`, `wordingAndStructureAreReportedUntilTheyAreFixed`, `aCatalogThatIsNotAnObjectAndABlankProjectAreRefused`.
