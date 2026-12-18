# FeatureDoc

Package `com.davidparry.factory.specmcp.features`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/FeatureDoc.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/FeatureDoc.java).

## The type

One feature file in full, as `feature_read` reports it: its tags with `@`, the comment lines above the feature keyword, the narrative under it one line per entry, its scenarios, and the comment block that closes the file.

Public surface:

- `FeatureDoc(String path, String name, List<String> tags, List<String> comments, List<String> description, List<ScenarioDoc> scenarios, List<String> trailing)`
- `FeatureSummary summary()`: The file as `feature_list` reports it.
- `List<String> allTags()`: Every tag the feature or any of its scenarios carries, each once, the feature's first.
- `Map<String, Object> tree()`: The file as ordered JSON members, empty header, narrative and closing block left out.

## Training

1. What is `FeatureDoc` responsible for?
2. Which methods does `FeatureDoc` expose?
3. Which project types use `FeatureDoc`?

### Answers

1. One feature file in full, as `feature_read` reports it: its tags with `@`, the comment lines above the feature keyword, the narrative under it one line per entry, its scenarios, and the comment block that closes the file.
2. `summary`, `allTags`, `tree`.
3. [FeatureEdit](FeatureEdit.md), [Gherkin](Gherkin.md) and [ProjectFeatures](ProjectFeatures.md).
