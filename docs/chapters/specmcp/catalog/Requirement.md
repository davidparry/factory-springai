# Requirement

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Requirement.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Requirement.java).

## The type

One requirement of a spec file, in the shape the file holds it. An ask preserves a request in the user's words and derives requirements; every other entry is an actionable requirement, which one scenario and one test can prove, and an entry without a `type` reads as one. A field that is absent from the file is null, or an empty list, and stays out of the file when written back.

Public surface:

- `String ASK = "ask_requirement"`: The `type` of an entry that preserves a request and links what was derived from it.
- `String ACTIONABLE = "actionable_requirement"`: The `type` of an entry one scenario and one test can prove.
- `String id = ""`
- `String title = ""`
- `String status = ""`
- `String story = ""`
- `List<String> acceptanceCriteria = new ArrayList<>()`
- `String featureFile`
- `List<String> productionFiles = new ArrayList<>()`
- `String type`
- `String request`
- `String parent`
- `List<String> derived = new ArrayList<>()`
- `Decomposition decomposition`
- `Acceptance acceptance`
- `List<Proposal> proposals = new ArrayList<>()`
- `List<Question> questions = new ArrayList<>()`
- `boolean isPending()`: Whether the status reads `pending`, in any ASCII case.
- `boolean isAsk()`: Whether this entry preserves a request.
- `Requirement copy()`: A copy that shares nothing with this one.

## Training

1. What is `Requirement` responsible for?
2. Which methods does `Requirement` expose?
3. Which project types use `Requirement`?

### Answers

1. One requirement of a spec file, in the shape the file holds it.
2. `isPending`, `isAsk`, `copy`.
3. [AskEdit](../tools/AskEdit.md), [Asks](../rules/Asks.md), [CatalogEdit](../tools/CatalogEdit.md), [Fingerprints](../rules/Fingerprints.md), [Ids](../rules/Ids.md), [Refiner](../rules/Refiner.md), [Spec](Spec.md), [SpecJson](SpecJson.md) and 3 more.
