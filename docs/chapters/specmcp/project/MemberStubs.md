# MemberStubs

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/MemberStubs.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/MemberStubs.java).

## The type

Methods added to a production type that exists already, for tests written before the code: in a class or a record each throws `UnsupportedOperationException`, as a stub's members do, and in an interface each is a default method that throws, or a static one. The type is a top-level class, interface or record in the unit's Java production root, in the file its name gives, read by `JavaOutline`. An enum or an annotation type, a type that is not there or not top-level, a source whose closing brace the scanner cannot find, and a method with the name and parameter types of one the type declares already, a record's accessors included, are refused, and nothing is written then. Parameter types are compared without their type arguments, spaces and package names, a varargs parameter as an array. Each import given that the file lacks is added after its own.

Public surface:

- `MemberStubs(Path root)`: The member stubs of the project at `root`, a real path.
- `Map<String, Object> add(Unit unit, String type, List<String> imports, List<Stubs.Method> methods)`: Add `methods` to `type`, a fully qualified name in `unit`, with `imports`.

## Training

1. What is `MemberStubs` responsible for?
2. Which methods does `MemberStubs` expose?
3. What does the test `aClassGetsPublicMethodsThatThrowAndTheImportsItLacks` cover?

### Answers

1. Methods added to a production type that exists already, for tests written before the code: in a class or a record each throws `UnsupportedOperationException`, as a stub's members do, and in an interface each is a default method that throws, or a static one.
2. `add`.
3. `aClassGetsPublicMethodsThatThrowAndTheImportsItLacks` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/MemberStubsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/MemberStubsTest.java) is the first test of `MemberStubs`. It exercises the behavior named by that method: a class gets public methods that throw and the imports it lacks. Other tests in that file: `anInterfaceGetsDefaultOrStaticMethodsAndARecordKeepsItsAccessors`, `aMethodTheTypeDeclaresOrOneListedTwiceIsRefusedAndNothingIsWritten`, `onlyATopLevelClassInterfaceOrRecordThatIsThereAndEndsGetsMethods`, `parameterTypesAreComparedWithoutTypeArgumentsSpacesOrPackages`.
