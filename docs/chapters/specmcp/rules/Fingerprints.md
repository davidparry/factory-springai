# Fingerprints

Package `com.davidparry.factory.specmcp.rules`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Fingerprints.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Fingerprints.java).

## The type

The identity of a piece of wording: sixteen hex digits of SHA-256 over the text with its whitespace collapsed. An acceptance, a proposal and a decomposition each record one, and a wording that changes in meaning no longer matches what was recorded; one that only changes in spacing still does.

Public surface:

- `static String of(String text)`: The fingerprint of `text`.
- `static String wording(String title, String story, List<String> criteria)`: The fingerprint of a wording: its title, story and criteria, one a line.
- `static String of(Requirement requirement)`: The fingerprint of what `requirement` says, and nothing about its files or its acceptance.

## Training

1. What is `Fingerprints` responsible for?
2. Which methods does `Fingerprints` expose?
3. What does the test `spacingDoesNotChangeAFingerprintButWordsDo` cover?

### Answers

1. The identity of a piece of wording: sixteen hex digits of SHA-256 over the text with its whitespace collapsed.
2. `of`, `wording`.
3. `spacingDoesNotChangeAFingerprintButWordsDo` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/FingerprintsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/FingerprintsTest.java) is the first test of `Fingerprints`. It exercises the behavior named by that method: spacing does not change a fingerprint but words do. Other tests in that file: `aJvmWithoutTheDigestCannotFingerprint`.
