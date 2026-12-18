# XmlOutline

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/XmlOutline.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/XmlOutline.java).

## The type

Where each element of a well-formed XML text starts and ends, so an edit can insert into the text and leave every other character, comments and formatting included, as it was. Comments, CDATA, processing instructions and the doctype are skipped; a quoted attribute value may hold a `>`.

Package-private and protected members:

- `static XmlOutline of(String text)`: The outline of `text`, which must be well-formed.
- `Optional<Element> find(String path)`: The first element at `path`.
- `List<Element> children(String path)`: The children of the element at `path`, in document order.

## Training

1. What is `XmlOutline` responsible for?
2. Which package-private or protected methods does `XmlOutline` declare?
3. What does the test `elementsAreFoundByPathPastCommentsCdataInstructionsTheDoctypeAndQuotedBrackets` cover?

### Answers

1. Where each element of a well-formed XML text starts and ends, so an edit can insert into the text and leave every other character, comments and formatting included, as it was.
2. `of`, `find`, `children`.
3. `elementsAreFoundByPathPastCommentsCdataInstructionsTheDoctypeAndQuotedBrackets` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/XmlOutlineTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/XmlOutlineTest.java) is the first test of `XmlOutline`. It exercises the behavior named by that method: elements are found by path past comments cdata instructions the doctype and quoted brackets.
