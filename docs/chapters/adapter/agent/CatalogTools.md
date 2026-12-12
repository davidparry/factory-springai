# CatalogTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CatalogTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CatalogTools.java).

## The type

The catalog tools for one checkout. They write `requirements/requirements.json` in that checkout and answer the deterministic checks. The model breaks the person's request into one business requirement per behavior, using the architecture overview and the existing design to keep a behavior that belongs on this project. These tools number them, link them to the ask, and say what is still wrong.

Public surface:

- `CatalogTools(Path checkout)`
- `String requirementAsk(String request)`
- `String requirementCreate(String title, String story, String acceptanceCriteria)`
- `String requirementReword(String id, String title, String story, String acceptanceCriteria)`
- `String validateSpec()`
- `String refineRequirement(String id)`
- `String requirementDecide()`
- `String listRequirements()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `@Tool` and `@ToolParam`.** Marks a Java method as a model tool and names its parameters. Board and memory-search tools are written this way. CatalogTools uses `Tool` in this file.

## Training

1. What is `CatalogTools` responsible for?
2. Which methods does `CatalogTools` expose?
3. What does the test `theToolsWriteTheCatalogAndReportAFileThatCannotBeReadOrWritten` cover?

### Answers

1. The catalog tools for one checkout.
2. `requirementAsk`, `requirementCreate`, `requirementReword`, `validateSpec`, `refineRequirement`, `requirementDecide`, `listRequirements`.
3. `theToolsWriteTheCatalogAndReportAFileThatCannotBeReadOrWritten` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CatalogToolsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CatalogToolsTest.java) is the first test of `CatalogTools`. It exercises the behavior named by that method: the tools write the catalog and report a file that cannot be read or written.
