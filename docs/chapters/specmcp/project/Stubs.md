# Stubs

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Stubs.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Stubs.java).

## The type

New production types the tests are written against before the code exists: a Java class whose every constructor and method throws `UnsupportedOperationException`, or an interface. Every name and type in the signature is checked against Java's grammar before anything is written, so the file holds nothing but the declarations asked for, and a type that already exists is never touched.

Public surface:

- `String CLASS = "class"`: A class stub.
- `String INTERFACE = "interface"`: An interface stub.
- `Stubs(Path root)`: The stubs of the project at `root`, a real path.
- `Map<String, Object> write(Unit unit, String type, String kind, List<String> imports, List<List<Parameter>> constructors, List<Method> methods)`: Write the `kind` stub `type`, a fully qualified name, into `unit`'s Java production root, with `imports`, one constructor per parameter list in `constructors`, and `methods`.

Nested record `Stubs.Parameter`: One parameter: its type as written and its name.

- `Parameter(String type, String name)`

Nested record `Stubs.Method`: One method: its name, its return type as written, its parameters, and whether it is static.

- `Method(String name, String returns, List<Parameter> parameters, boolean isStatic)`

## Training

1. What is `Stubs` responsible for?
2. Which methods does `Stubs` expose?
3. What does the test `aClassStubThrowsFromEveryConstructorAndMethod` cover?

### Answers

1. New production types the tests are written against before the code exists: a Java class whose every constructor and method throws `UnsupportedOperationException`, or an interface.
2. `write`.
3. `aClassStubThrowsFromEveryConstructorAndMethod` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/StubsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/StubsTest.java) is the first test of `Stubs`. It exercises the behavior named by that method: a class stub throws from every constructor and method. Other tests in that file: `anInterfaceStubDeclaresItsMethodsAndThrowsOnlyFromStaticOnes`, `aNameOrTypeOutsideJavasGrammarIsRefusedBeforeAnythingIsWritten`, `anExistingTypeOrAUnitWithoutJavaProductionCodeGetsNoStub`.
