# Xml

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Xml.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Xml.java).

## The type

XML a project holds, such as a POM or a JUnit report, read without a DTD or an external entity, so a file from the client's repository cannot reach outside it. Elements are found by name, namespaces ignored.

Public surface:

- `static Optional<Element> parse(String text)`: The root element of `text`, empty when it is not well-formed XML.
- `static List<Element> elements(Element parent)`: The child elements of `parent`, in document order.
- `static List<Element> children(Element parent, String name)`: The child elements of `parent` named `name`, in document order.
- `static Optional<Element> child(Element parent, String name)`: The first child element of `parent` named `name`.
- `static String text(Element parent, String name)`: The trimmed text of the child `name` of `parent`, or null when there is none.
- `static List<Element> at(Element parent, String path)`: The child elements of the element at `path` under `parent`, such as `dependencies/dependency`.

## Training

1. What is `Xml` responsible for?
2. Which methods does `Xml` expose?
3. What does the test `elementsAreFoundByNameAtAnyPath` cover?

### Answers

1. XML a project holds, such as a POM or a JUnit report, read without a DTD or an external entity, so a file from the client's repository cannot reach outside it.
2. `parse`, `elements`, `children`, `child`, `text`, `at`.
3. `elementsAreFoundByNameAtAnyPath` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/XmlTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/XmlTest.java) is the first test of `Xml`. It exercises the behavior named by that method: elements are found by name at any path. Other tests in that file: `textThatIsNotWellFormedOrCarriesADoctypeIsNotRead`.
