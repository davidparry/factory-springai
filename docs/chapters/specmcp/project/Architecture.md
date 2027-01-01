# Architecture

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Architecture.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Architecture.java).

## The type

How code is organized in each language and test framework, read from `project/architecture.json`: per language the conventions for where a type, a function or a method belongs, and the patterns whose first group names a declaration in a language the server has no scanner for; per framework, keyed by its id in `project/signatures.json`, the conventions for its layers and its tests. `forbidden` lists the dependency rules production code keeps. `source_outline` reports these beside a unit's code, so a reviewer measures new code against them.

Public surface:

- `Architecture(List<Language> languages, List<Framework> frameworks, List<String> forbidden)`
- `static Architecture load()`: The definitions the server was built with.
- `Optional<Language> language(String id)`: The language with `id`.
- `Optional<Framework> framework(String id)`: The framework with `id`.

Nested record `Architecture.Language`: One language: its conventions, and its declaration patterns, each a multi-line regular expression whose first group is the name declared.

- `Language(String id, List<String> conventions, List<Declaration> declarations)`

Nested record `Architecture.Declaration`: One declaration pattern: what it finds, `type`, `constructor` or `function`, and the pattern.

- `Declaration(String kind, String pattern)`

Nested record `Architecture.Framework`: One framework, by its id in the signatures, and its conventions.

- `Framework(String id, List<String> conventions)`

## Training

1. What is `Architecture` responsible for?
2. Which methods does `Architecture` expose?
3. What does the test `everyLanguageAndFrameworkTheInspectorFindsHasConventionsAndOnlyThoseDo` cover?

### Answers

1. How code is organized in each language and test framework, read from `project/architecture.json`: per language the conventions for where a type, a function or a method belongs, and the patterns whose first group names a declaration in a language the server has no scanner for; per framework, keyed by its id in `project/signatures.json`, the conventions for its layers and its tests.
2. `load`, `language`, `framework`.
3. `everyLanguageAndFrameworkTheInspectorFindsHasConventionsAndOnlyThoseDo` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/ArchitectureTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/ArchitectureTest.java) is the first test of `Architecture`. It exercises the behavior named by that method: every language and framework the inspector finds has conventions and only those do. Other tests in that file: `eachDeclarationPatternCapturesTheNameItDeclares`, `whatTheDataLeavesOutReadsAsEmpty`.
