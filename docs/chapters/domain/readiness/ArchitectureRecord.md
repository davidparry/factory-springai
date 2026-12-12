# ArchitectureRecord

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureRecord.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureRecord.java).

## The type

The long-term picture of one repository: who asked, the commit and source fingerprint it was read from, the hash of the narrative plus every stored area brief, the narrative, and the area index. The subject is `architecture:<url>`. The text is the fields, one area a line, then `---`, then the narrative.

Public surface:

- `ArchitectureRecord(String url, String clientId, String commit, String fingerprint, String understandingHash, String narrative, List<ArchitectureArea> areas)`
- `static String subject(String url)`: The subject of this repository's rollup.
- `static String subject(String url, String areaId)`: The subject of one area of `url`.
- `String preface()`: What a later agent is shown: the repository, both hashes, the area index, and the narrative.
- `String text()`: The proposition text.
- `static ArchitectureRecord parse(String text)`: The record `text()` wrote.

## Training

1. What is `ArchitectureRecord` responsible for?
2. Which methods does `ArchitectureRecord` expose?
3. Which project types use `ArchitectureRecord`?

### Answers

1. The long-term picture of one repository: who asked, the commit and source fingerprint it was read from, the hash of the narrative plus every stored area brief, the narrative, and the area index.
2. `subject`, `preface`, `text`, `parse`.
3. [ArchitectureMemory](../../adapter/readiness/ArchitectureMemory.md) and [ArchitectureSurveys](../../adapter/readiness/ArchitectureSurveys.md).
