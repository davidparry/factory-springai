# Question

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Question.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Question.java).

## The type

A clarification an ask's decomposition could not settle on its own. An unanswered blocking question keeps the ask from being ready.

Public surface:

- `long number`
- `String text = ""`
- `boolean blocking`
- `String answer`
- `Question copy()`: A copy that shares nothing with this one.

## Training

1. What is `Question` responsible for?
2. Which methods does `Question` expose?
3. Which project types use `Question`?

### Answers

1. A clarification an ask's decomposition could not settle on its own.
2. `copy`.
3. [AskEdit](../tools/AskEdit.md), [Asks](../rules/Asks.md), [Requirement](Requirement.md), [SpecJson](SpecJson.md) and [SpecWrites](../tools/SpecWrites.md).
