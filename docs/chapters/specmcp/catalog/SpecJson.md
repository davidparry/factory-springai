# SpecJson

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecJson.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecJson.java).

## The type

A spec document read from and written to JSON. Reading takes a missing optional field as empty and ignores fields it does not know; a field of the wrong type, a missing required one or an unknown status is refused with what was found. Writing puts the fields in the order the file has always had them and leaves out every empty optional one, so a rewrite changes only what the edit changed.

Public surface:

- `static Spec read(String content, String label)`: The document `content` holds; a refusal names it `label`.
- `static String render(Spec spec)`: `spec` as its file holds it: indented, and ending in a newline.
- `static Map<String, Object> tree(Spec spec)`: `spec` as ordered JSON members.
- `static Map<String, Object> tree(Requirement requirement)`: `requirement` as ordered JSON members.
- `static Map<String, Object> tree(Question question)`: `question` as ordered JSON members.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SpecJson uses `JacksonException` in this file.

## Training

1. What is `SpecJson` responsible for?
2. Which methods does `SpecJson` expose?
3. What does the test `aDocumentReadsBackAsItWasWritten` cover?

### Answers

1. A spec document read from and written to JSON.
2. `read`, `render`, `tree`.
3. `aDocumentReadsBackAsItWasWritten` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/SpecJsonTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/SpecJsonTest.java) is the first test of `SpecJson`. It exercises the behavior named by that method: a document reads back as it was written. Other tests in that file: `absentOptionalsAndFlagsReadAsEmpty`, `textThatIsNotJsonIsRefusedWithTheParsersReason`, `aDocumentThatIsNotASpecIsRefusedWithWhatWasFound`.
