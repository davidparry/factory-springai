# SpecException

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecException.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecException.java).

## The type

A refusal or a failure, worded for whoever called the tool: what is wrong and which tool or edit fixes it. A tool replies with the message as its error.

Public surface:

- `SpecException(String message)`

## Training

1. What is `SpecException` responsible for?
2. Where does `SpecException` live?
3. Which project types use `SpecException`?

### Answers

1. A refusal or a failure, worded for whoever called the tool: what is wrong and which tool or edit fixes it.
2. `factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecException.java`.
3. [Acceptance](Acceptance.md), [Arguments](../tools/Arguments.md), [AskEdit](../tools/AskEdit.md), [CatalogFiles](CatalogFiles.md), [FeatureEdit](../features/FeatureEdit.md), [Gherkin](../features/Gherkin.md), [Inspection](../project/Inspection.md), [MemberStubs](../project/MemberStubs.md) and 16 more.
