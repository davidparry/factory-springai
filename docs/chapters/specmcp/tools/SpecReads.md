# SpecReads

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/SpecReads.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/SpecReads.java).

## The type

The tools that only read: the requirement list, one requirement with its locations and workflow hint, the feature files, catalog validation, and the wording review. Nothing here writes a file.

Package-private and protected members:

- `Map<String, Object> list(Arguments arguments)`: Every requirement in catalog order, each naming the file it lives in.
- `Map<String, Object> get(Arguments arguments)`: One requirement with where its scenario, steps, test and code go, and what to do next.
- `Map<String, Object> validate(Arguments arguments)`: The catalog checked as it stands on disk: a load failure is the one issue.
- `Map<String, Object> refine(Arguments arguments)`: The wording review of one requirement, by the deterministic rules alone.
- `List<Map<String, Object>> featureList(Arguments arguments)`: Every feature file under the project root: path, feature name and scenario count.
- `Map<String, Object> featureRead(Arguments arguments)`: One parsed feature file: tags, scenarios and steps.

## Training

1. What is `SpecReads` responsible for?
2. Which package-private or protected methods does `SpecReads` declare?
3. Which project types use `SpecReads`?

### Answers

1. The tools that only read: the requirement list, one requirement with its locations and workflow hint, the feature files, catalog validation, and the wording review.
2. `list`, `get`, `validate`, `refine`, `featureList`, `featureRead`.
3. [SpecTools](SpecTools.md).
