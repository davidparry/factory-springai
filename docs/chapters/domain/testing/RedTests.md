# RedTests

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/RedTests.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/RedTests.java).

## The type

Structured output of the `tests.unit` agent: the test sources to write, each naming the requirements its tests cover, the production stubs the tests call, each a new type whose every member throws `UnsupportedOperationException("not implemented: ...")`, and the methods the tests call on types that exist, each added so it throws the same way. The factory writes them through the spec server, runs the unit's tests and fills `run()` with that run, so the run is optional in the agent's schema, and whatever the agent put there is dropped. The methods are optional too, as most tests add none.

Public surface:

- `RedTests(List<TestFile> files, List<Stub> stubs, List<Members> members, TestRun run, List<TestRun> runs, String fingerprint)`
- `RedTests(List<TestFile> files, List<Stub> stubs, List<Members> members, TestRun run)`
- `RedTests(List<TestFile> files, List<Stub> stubs, TestRun run)`: Test files and stubs that add no method to a type that exists.
- `RedTests withRun(TestRun made)`: The same files, stubs and methods, with the run the factory made of them, or with none.
- `RedTests withRuns(TestRun shown, List<TestRun> observed, String snapshot)`: The observed runs of this round, with one summary for existing readers.

Nested record `RedTests.TestFile`: A test source: a unit test or a step definition class, under one of the unit's test roots.

- `TestFile(String repository, String unit, String path, String content, List<String> requirementIds)`
- `List<String> tagged()`: The ids the file lists and also tags with `@Tag("...")`: the requirements its unit tests cover.

Nested record `RedTests.Stub`: A production type the tests call that does not exist yet: its fully qualified name, whether it is a `class` or an `interface`, its imports, constructors and methods.

- `Stub(String repository, String unit, String type, String kind, List<String> imports, List<Constructor> constructors, List<Method> methods)`

Nested record `RedTests.Members`: Methods the tests call on a production type that exists already: its fully qualified name, the imports the methods need, and the methods.

- `Members(String repository, String unit, String type, List<String> imports, List<Method> methods)`

Nested record `RedTests.Constructor`: A constructor's parameters.

- `Constructor(List<Parameter> parameters)`

Nested record `RedTests.Method`: A method: its name, its return type (`void` when blank), its parameters, and whether it is static.

- `Method(String name, String returns, List<Parameter> parameters, boolean isStatic)`

Nested record `RedTests.Parameter`: A parameter: its Java type and its name.

- `Parameter(String type, String name)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. RedTests uses `JsonProperty` in this file.

## Training

1. What is `RedTests` responsible for?
2. Which methods does `RedTests` expose?
3. What does the test `nullConstructorArgumentsNormalizeToEmptyCollectionsAndNoFingerprint` cover?

### Answers

1. Structured output of the `tests.unit` agent: the test sources to write, each naming the requirements its tests cover, the production stubs the tests call, each a new type whose every member throws `UnsupportedOperationException("not implemented: ...")`, and the methods the tests call on types that exist, each added so it throws the same way.
2. `withRun`, `withRuns`.
3. `nullConstructorArgumentsNormalizeToEmptyCollectionsAndNoFingerprint` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/RedTestsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/RedTestsTest.java) is the first test of `RedTests`. It exercises the behavior named by that method: null constructor arguments normalize to empty collections and no fingerprint. Other tests in that file: `olderOutputsWithoutObservedEvidenceStillDecode`.
