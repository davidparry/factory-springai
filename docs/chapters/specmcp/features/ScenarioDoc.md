# ScenarioDoc

Package `com.davidparry.factory.specmcp.features`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/ScenarioDoc.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/ScenarioDoc.java).

## The type

One scenario: its name, its tags with `@`, and its steps as written, keyword first.

Public surface:

- `ScenarioDoc(String name, List<String> tags, List<String> steps)`
- `Map<String, Object> tree()`: The scenario as ordered JSON members.

## Training

1. What is `ScenarioDoc` responsible for?
2. Which methods does `ScenarioDoc` expose?
3. Which project types use `ScenarioDoc`?

### Answers

1. One scenario: its name, its tags with `@`, and its steps as written, keyword first.
2. `tree`.
3. [FeatureDoc](FeatureDoc.md), [FeatureEdit](FeatureEdit.md) and [Gherkin](Gherkin.md).
