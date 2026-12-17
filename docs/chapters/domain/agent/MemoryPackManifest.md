# MemoryPackManifest

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryPackManifest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryPackManifest.java).

## The type

How one call's memory was chosen: the board head and session generation it was read at, the profile revision it was composed under, what was selected, what was left out and why, the room memory had and took, and a digest of all of it, which the attempt record keeps.

Public surface:

- `MemoryPackManifest(long boardHead, long sessionGeneration, String profileRevision, List<String> selected, List<Omission> omitted, int budgetTokens, int memoryTokens, String digest)`
- `static MemoryPackManifest of(long boardHead, long sessionGeneration, String profileRevision, List<String> selected, List<Omission> omitted, int budgetTokens, int memoryTokens)`: The manifest of these choices, with the digest of their canonical form.

Nested record `MemoryPackManifest.Omission`: A memory a source offered that the prompt does not hold, and why.

- `Omission(String id, OmissionReason reason)`

## Training

1. What is `MemoryPackManifest` responsible for?
2. Which methods does `MemoryPackManifest` expose?
3. What does the test `theDigestIsOfEveryChoiceInItsCanonicalForm` cover?

### Answers

1. How one call's memory was chosen: the board head and session generation it was read at, the profile revision it was composed under, what was selected, what was left out and why, the room memory had and took, and a digest of all of it, which the attempt record keeps.
2. `of`.
3. `theDigestIsOfEveryChoiceInItsCanonicalForm` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/MemoryPackManifestTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/MemoryPackManifestTest.java): The digest is of the manifest's canonical form, so the same choices always give the same digest. Other tests in that file: `everyChoiceChangesTheDigest`, `anOmissionNeedsAnIdAndAReasonAndAManifestItsDigest`, `eachReasonHasALowercaseDashedCode`.
