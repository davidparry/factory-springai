# Spec

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Spec.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Spec.java).

## The type

One spec document. The root, `requirements/requirements.json`, names the project and may include child documents of the same shape, each path relative to the directory of the document declaring it.

Public surface:

- `String project = ""`
- `String description`
- `List<String> includes = new ArrayList<>()`
- `List<Requirement> requirements = new ArrayList<>()`
- `Spec copy()`: A copy that shares nothing with this one.

## Training

1. What is `Spec` responsible for?
2. Which methods does `Spec` expose?
3. Which project types use `Spec`?

### Answers

1. One spec document.
2. `copy`.
3. [Asks](../rules/Asks.md), [CatalogEdit](../tools/CatalogEdit.md), [CatalogFiles](CatalogFiles.md), [SpecCatalog](SpecCatalog.md), [SpecFile](SpecFile.md), [SpecJson](SpecJson.md), [SpecReads](../tools/SpecReads.md), [SpecWrites](../tools/SpecWrites.md) and 1 more.
