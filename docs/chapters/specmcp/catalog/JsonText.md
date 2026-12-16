# JsonText

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/JsonText.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/JsonText.java).

## The type

JSON in the layout every catalog file and tool reply has always had: two spaces a level, one member or element a line, `"key": value`, `[]` and `{}` for empty containers, and only a quote, a backslash and control characters escaped. A file written in another layout would show every line as changed in the checkout's diff.

Public surface:

- `static String pretty(Object value)`: `value` as indented JSON.

## Training

1. What is `JsonText` responsible for?
2. Which methods does `JsonText` expose?
3. What does the test `membersAndElementsTakeALineEachAndEmptyContainersStayShut` cover?

### Answers

1. JSON in the layout every catalog file and tool reply has always had: two spaces a level, one member or element a line, `"key": value`, `[]` and `{}` for empty containers, and only a quote, a backslash and control characters escaped.
2. `pretty`.
3. `membersAndElementsTakeALineEachAndEmptyContainersStayShut` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/JsonTextTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/JsonTextTest.java) is the first test of `JsonText`. It exercises the behavior named by that method: members and elements take a line each and empty containers stay shut. Other tests in that file: `onlyQuotesBackslashesAndControlCharactersAreEscaped`, `aValueJsonHasNoWordForIsRefused`.
