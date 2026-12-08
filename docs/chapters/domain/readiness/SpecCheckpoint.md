# SpecCheckpoint

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/SpecCheckpoint.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/SpecCheckpoint.java).

## The type

The restore point of one checkout's spec catalog: the SHA-256 of `requirements/requirements.json`, and the local branch and commit that hold those bytes. The commit is not pushed and does not use the git server's SSH gate.

Public surface:

- `static String hash(byte[] bytes)`: SHA-256 of `bytes`, as lowercase hex.
- `static List<String> lines(Path catalog)`: Acceptance-criterion lines in the catalog file, `AC-1: ...`.
- `static Point commit(Path checkout, Path catalog, String remote, String session, int version, String contentHash)`: Commits `checkout` on `factory/<session>` and reads the branch and commit back.
- `static String text(Point point)`: The proposition text: one field a line, so a later pass can read the recorded hash back.
- `static Point parse(String text)`: The point `text` wrote.

Nested record `SpecCheckpoint.Point`: One recorded catalog: where it lives, the remote it came from, and the commit that restores it.

- `Point(String checkout, String catalog, String remote, String contentHash, String branch, String version, String commit)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SpecCheckpoint uses `JsonNode` in this file.

## Training

1. What is `SpecCheckpoint` responsible for?
2. Which methods does `SpecCheckpoint` expose?
3. What does the test `aCatalogFileBecomesNumberedLinesAndACommitOnTheFactoryBranch` cover?

### Answers

1. The restore point of one checkout's spec catalog: the SHA-256 of `requirements/requirements.json`, and the local branch and commit that hold those bytes.
2. `hash`, `lines`, `commit`, `text`, `parse`.
3. `aCatalogFileBecomesNumberedLinesAndACommitOnTheFactoryBranch` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/SpecCheckpointTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/SpecCheckpointTest.java) is the first test of `SpecCheckpoint`. It exercises the behavior named by that method: a catalog file becomes numbered lines and a commit on the factory branch. Other tests in that file: `aCheckoutThatIsNotARepositoryAndARecordMissingAFieldAreRefused`, `aCommitTheRepositoryRefusesIsReported`, `anInterruptedCheckoutIsRefused`, `aLineWithoutAColonIsSkippedAndABlankFieldIsRefused`, `aCheckoutDirectoryThatIsNotThereCannotRunGit`.
