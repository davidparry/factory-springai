# CatalogEdit

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/CatalogEdit.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/CatalogEdit.java).

## The type

One mutation's view of the catalog. Every requirement written through it lands in the file that declares it, the merged view follows in the same move, and the files touched are remembered, so the write at the end covers exactly what changed and nothing keeps two copies in step by hand.

Package-private and protected members:

- `SpecCatalog catalog()`
- `Spec merged()`
- `SortedSet<String> touched()`: The catalog files this edit changed, in path order.
- `Requirement get(String id)`: The requirement `id` as it now stands, or null.
- `Requirement require(String id)`: A copy of the requirement `id`, refused when there is none.
- `String fileOf(String id)`: The catalog file declaring `id`, which the caller has found in the merged view.
- `String put(Requirement requirement)`: Write a requirement already in the catalog back into its file.
- `void insert(String file, Requirement requirement)`: Add a new requirement to `file`, which is one of the catalog's files.
- `void remove(String id)`: Take the requirement `id` out of the catalog.
- `void clearAcceptance(String id)`: The acceptance of `id` falls away, when it is still in the catalog.
- `Asks.Readiness settleAsk(String askId)`: Re-derive the ask `askId` from its children as they now stand, in the file it lives in.
- `static void replace(Spec spec, Requirement requirement)`: `requirement` in place of the entry with its id, or added when there is none.

## Training

1. What is `CatalogEdit` responsible for?
2. Which package-private or protected methods does `CatalogEdit` declare?
3. Which project types use `CatalogEdit`?

### Answers

1. One mutation's view of the catalog.
2. `catalog`, `merged`, `touched`, `get`, `require`, `fileOf`, `put`, `insert`, `remove`, `clearAcceptance`, `settleAsk`, `replace`.
3. [AskEdit](AskEdit.md) and [SpecWrites](SpecWrites.md).
