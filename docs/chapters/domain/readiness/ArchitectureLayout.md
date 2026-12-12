# ArchitectureLayout

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureLayout.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureLayout.java).

## The type

How a checkout becomes areas, and how those areas are hashed. The model never sees the tree. An area is one build module when the repository has several, otherwise one top-level source root when it has several, otherwise the repository. An area whose excerpt would not fit the tool-result cap is split at the next directory. The source fingerprint is the SHA-256 of the commit and the sorted area hashes. The understanding hash is the SHA-256 of the narrative and every stored area brief, in area-id order.

Public surface:

- `int EXCERPT_LIMIT = 4_000`: Characters of an excerpt that still fit a tool result.
- `static String typeName(String path, String head)`: The public type declared in the opening lines of `path`, or empty when none is, or the file is not a source the layout reads types from.
- `static List<Planned> areas(List<SourceFile> files, Map<String, String> markers)`: The areas of `files`.
- `static String fingerprint(String commit, List<ArchitectureArea> areas)`: SHA-256 of `commit` and the areas' source hashes, areas sorted by id.
- `static String understanding(String narrative, List<AreaBrief> briefs)`: SHA-256 of the narrative and every brief, briefs sorted by area id.
- `static String excerpt(String build, String readme, List<String> typeNames)`: The excerpt a model is shown for one area: its build file, its readme, and its type names, cut so the whole excerpt stays within `EXCERPT_LIMIT`.
- `static String marker(String prefix, Map<String, String> markers)`: The build file under `prefix`, or empty when that area has none.
- `static String readme(String prefix, Map<String, String> markers)`: The readme under `prefix`, or empty when that area has none.
- `static boolean excluded(String path)`: Whether `path` is a build output, a dependency directory, or a file inside one.

Nested record `ArchitectureLayout.Planned`: One area as planned, or a split whose leaves are `children()`.

- `Planned(String id, String line, String sourceHash, List<SourceFile> files, List<Planned> children)`
- `ArchitectureArea area()`: The area a run stores.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ArchitectureLayout uses `JsonNode` in this file.

## Training

1. What is `ArchitectureLayout` responsible for?
2. Which methods does `ArchitectureLayout` expose?
3. What does the test `aMavenReactorBecomesOneAreaPerModuleAndTheFingerprintFollowsTheCommit` cover?

### Answers

1. How a checkout becomes areas, and how those areas are hashed.
2. `typeName`, `areas`, `fingerprint`, `understanding`, `excerpt`, `marker`, `readme`, `excluded`.
3. `aMavenReactorBecomesOneAreaPerModuleAndTheFingerprintFollowsTheCommit` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/ArchitectureLayoutTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/ArchitectureLayoutTest.java) is the first test of `ArchitectureLayout`. It exercises the behavior named by that method: a maven reactor becomes one area per module and the fingerprint follows the commit. Other tests in that file: `anAreaWhoseExcerptDoesNotFitIsSplitAtTheNextDirectory`, `theUnderstandingHashCoversTheNarrativeAndEveryBriefInAnyOrder`, `aRecordRoundTripsAndABriefRoundTrips`, `buildOutputAndAJavaTypeAreReadTheWayTheIndexNeeds`, `gradleNpmAndGoModulesBecomeAreasAndUnsafeNamesAreDropped`, `oneDirectoryWithFilesBesideItSplitsAndASingleDeepDirectoryStaysOneLeaf`, `hashesMarkersAndTypeNamesCoverTheEmptyAndCappedCases`.
