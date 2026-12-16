# SpecFile

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecFile.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecFile.java).

## The type

One spec document of a catalog and where it lives, relative to the directory of the root document: `requirements.json` for the root, `payments.json` for a file beside it.

Public surface:

- `SpecFile(String path, Spec spec)`
- `SpecFile copy()`: A copy that shares nothing with this one.

## Training

1. What is `SpecFile` responsible for?
2. Which methods does `SpecFile` expose?
3. Which project types use `SpecFile`?

### Answers

1. One spec document of a catalog and where it lives, relative to the directory of the root document: `requirements.json` for the root, `payments.json` for a file beside it.
2. `copy`.
3. [CatalogFiles](CatalogFiles.md), [Ids](../rules/Ids.md), [SpecCatalog](SpecCatalog.md) and [Validator](../rules/Validator.md).
