# JavaOutline

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/JavaOutline.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/JavaOutline.java).

## The type

The declarations of one Java source, read without compiling it: its package and imports, and for each top-level type its declaration, enum constants, fields, constructors and method signatures and the types nested in it, each member with the line it starts on. Comments, string and character literals and text blocks are skipped and brackets are counted, so a brace or a keyword inside any of them changes nothing. A nested type is named in the outline of the type it sits in, not outlined itself. Source the scanner cannot follow gives a partial outline, never an error.

Package-private and protected members:

- `static JavaOutline of(String text)`: The outline of `text`.
- `String pkg()`: The package declared, or null for the default package.
- `int packageEnd()`: The offset just past the package declaration, or 0 when there is none.
- `List<Import> imports()`
- `List<Type> types()`: The top-level types, in the order they are declared.
- `Optional<Type> type(String name)`: The top-level type named `name`.

## Training

1. What is `JavaOutline` responsible for?
2. Which package-private or protected methods does `JavaOutline` declare?
3. What does the test `aClassGivesItsPackageImportsDeclarationAndMembersWithTheirLines` cover?

### Answers

1. The declarations of one Java source, read without compiling it: its package and imports, and for each top-level type its declaration, enum constants, fields, constructors and method signatures and the types nested in it, each member with the line it starts on.
2. `of`, `pkg`, `packageEnd`, `imports`, `types`, `type`.
3. `aClassGivesItsPackageImportsDeclarationAndMembersWithTheirLines` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/JavaOutlineTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/JavaOutlineTest.java) is the first test of `JavaOutline`. It exercises the behavior named by that method: a class gives its package imports declaration and members with their lines. Other tests in that file: `enumsRecordsSealedInterfacesAndAnnotationTypesAreRead`, `sourceTheScannerCannotFollowGivesAPartialOutline`, `linesAreCountedFromOneAndReadBackWithoutTheirBreaks`.
