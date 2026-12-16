# Acceptance

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Acceptance.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Acceptance.java).

## The type

The acceptance a derived requirement carries: who gave it, and the fingerprint of the wording they accepted. A wording that changes in meaning no longer matches it.

Public surface:

- `Acceptance(By by, String wording)`

Nested enum `Acceptance.By`: Who accepted a proposal.

- `AUTOMATIC`: The rules passed it and no one was asked.
- `USER`: A person approved it.
- `static By parse(String text)`: The two words the tools take, and nothing else, so a typo is never read as either party's decision.

## Training

1. What is `Acceptance` responsible for?
2. How is a `Acceptance` constructed?
3. Which project types use `Acceptance`?

### Answers

1. The acceptance a derived requirement carries: who gave it, and the fingerprint of the wording they accepted.
2. `Acceptance(By by, String wording)`
3. [Arguments](../tools/Arguments.md), [AskEdit](../tools/AskEdit.md), [Asks](../rules/Asks.md), [Requirement](Requirement.md), [SpecJson](SpecJson.md) and [SpecWrites](../tools/SpecWrites.md).
