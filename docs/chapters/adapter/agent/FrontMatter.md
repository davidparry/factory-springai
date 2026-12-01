# FrontMatter

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/FrontMatter.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/FrontMatter.java).

## The type

Splits an optional YAML front matter block from a markdown body. The attributes are the parsed YAML as it stands, a key without a value included, for `YamlBinding` to bind and check.

Public surface:

- `static Parsed parse(String raw)`: The front matter and stripped body of `raw`; text that does not open with `---` is all body, and an unclosed block or one that is not a YAML mapping is refused.

Nested record `FrontMatter.Parsed`: A document's front matter attributes, empty when it has none, and its body.

- `Parsed(Map<String, Object> attributes, String body)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SnakeYAML.** Parses YAML into maps and lists: an agent pack's front matter and the model profile seeds. YamlBinding then binds the maps to records. FrontMatter uses `Yaml` in this file.

## Training

1. What is `FrontMatter` responsible for?
2. Which methods does `FrontMatter` expose?
3. What does the test `splitsYamlAttributesFromTheBody` cover?

### Answers

1. Splits an optional YAML front matter block from a markdown body.
2. `parse`.
3. `splitsYamlAttributesFromTheBody` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/FrontMatterTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/FrontMatterTest.java) is the first test of `FrontMatter`. It exercises the behavior named by that method: splits yaml attributes from the body. Other tests in that file: `aDocumentWithoutFrontMatterIsAllBody`, `aKeyWithoutAValueIsKeptForTheBinderToTreatAsUnset`, `anUnclosedFenceIsRejected`, `frontMatterIsAMappingOrNothingAndTheDocumentMustExist`, `aParsedDocumentMissingItsPartsHasNone`.
