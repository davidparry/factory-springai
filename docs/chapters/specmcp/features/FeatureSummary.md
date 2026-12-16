# FeatureSummary

Package `com.davidparry.factory.specmcp.features`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/FeatureSummary.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/FeatureSummary.java).

## The type

One feature file as a listing shows it: where it is, its name, and how many scenarios it holds.

Public surface:

- `FeatureSummary(String path, String name, int scenarioCount)`
- `Map<String, Object> tree()`: The summary as ordered JSON members.

## Training

1. What is `FeatureSummary` responsible for?
2. Which methods does `FeatureSummary` expose?
3. Which project types use `FeatureSummary`?

### Answers

1. One feature file as a listing shows it: where it is, its name, and how many scenarios it holds.
2. `tree`.
3. [FeatureDoc](FeatureDoc.md), [ProjectFeatures](ProjectFeatures.md), [SpecReads](../tools/SpecReads.md) and [SpecWrites](../tools/SpecWrites.md).
