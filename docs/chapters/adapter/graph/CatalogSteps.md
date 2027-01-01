# CatalogSteps

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/CatalogSteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/CatalogSteps.java).

## The type

The catalog and technical writes a pass records into the checkouts before the attempt succeeds.

Package-private and protected members:

- `List<String> write(Object value)`: Writes a catalog or technical reply into the checkouts' spec catalogs, and the technical design into their design directories, ending with what the design review rounds found, before the attempt is recorded as succeeded, so a write the spec server refuses fails the attempt.
- `void accept(CatalogDraft draft, List<String> asks)`: Records the asks the catalog step wrote, in place of those of an earlier pass, and the name and version of the spec server that wrote them, then posts its criteria and records the catalog.

## Training

1. What is `CatalogSteps` responsible for?
2. Which package-private or protected methods does `CatalogSteps` declare?
3. Which project types use `CatalogSteps`?

### Answers

1. The catalog and technical writes a pass records into the checkouts before the attempt succeeds.
2. `write`, `accept`.
3. [RunPass](RunPass.md).
