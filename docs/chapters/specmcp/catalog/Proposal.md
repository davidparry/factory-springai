# Proposal

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Proposal.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Proposal.java).

## The type

One requirement proposed for an ask, accepted or not. An accepted proposal names the requirement it became; the others are the record of what was proposed and why it is not in the spec.

Public surface:

- `long number`
- `String title = ""`
- `String story = ""`
- `List<String> acceptanceCriteria = new ArrayList<>()`
- `String fingerprint = ""`
- `Status status = Status.PENDING`
- `String requirement`
- `String reason`
- `List<String> findings = new ArrayList<>()`
- `Proposal copy()`: A copy that shares nothing with this one.

Nested enum `Proposal.Status`: Where a proposal stands.

- `PENDING`: Proposed and not yet decided, or accepted once and then reworded.
- `ACCEPTED`: A requirement of the spec, named in `requirement`.
- `REJECTED`: Turned down and waiting on a revision; it keeps the ask from being ready.
- `EXCLUDED`: Put out of scope; it does not keep the ask from being ready.

## Training

1. What is `Proposal` responsible for?
2. Which methods does `Proposal` expose?
3. Which project types use `Proposal`?

### Answers

1. One requirement proposed for an ask, accepted or not.
2. `copy`.
3. [AskEdit](../tools/AskEdit.md), [Asks](../rules/Asks.md), [Requirement](Requirement.md), [SpecJson](SpecJson.md), [SpecReads](../tools/SpecReads.md), [SpecWrites](../tools/SpecWrites.md) and [Validator](../rules/Validator.md).
