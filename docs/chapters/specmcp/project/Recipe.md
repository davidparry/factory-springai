# Recipe

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Recipe.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Recipe.java).

## The type

One way to add a test framework to a unit, read from `project/recipes/<id>/recipe.json`: the BOMs it imports, the dependencies it adds, the build tasks it switches on, and the files it writes from the templates under `project/templates`. Versions were filled in from the factory's own build, so a project set up here tests on the releases the factory does. `when` names an option that must be true, and `unless` a framework or platform whose presence makes the entry unnecessary.

Public surface:

- `Recipe(String id, String ecosystem, String summary, List<String> closes, List<Option> options, List<Artifact> imports, List<Artifact> dependencies, List<String> tasks, List<FileTemplate> files)`
- `static Optional<Recipe> load(String id)`: The recipe `id`, empty when the server has none by that name.
- `static String template(String name)`: The text of the template `name`.

Nested record `Recipe.Option`: One option a caller may pass, and what it does.

- `Option(String name, String description)`

Nested record `Recipe.Artifact`: One dependency or BOM import: its coordinate, its version when it is not managed, and where it goes.

- `Artifact(String coordinate, String version, String scope, String configuration, String when, String unless)`
- `String group()`: The group id.
- `String artifact()`: The artifact id.

Nested record `Recipe.FileTemplate`: One file the recipe writes: the template, where it goes, and how it meets a file already there.

- `FileTemplate(String template, String path, String when, String merge)`

## Training

1. What is `Recipe` responsible for?
2. Which methods does `Recipe` expose?
3. Which project types use `Recipe`?

### Answers

1. One way to add a test framework to a unit, read from `project/recipes/<id>/recipe.json`: the BOMs it imports, the dependencies it adds, the build tasks it switches on, and the files it writes from the templates under `project/templates`.
2. `load`, `template`.
3. [ProjectInspector](ProjectInspector.md) and [TestSetup](TestSetup.md).
