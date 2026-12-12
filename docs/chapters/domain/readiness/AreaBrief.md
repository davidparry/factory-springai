# AreaBrief

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/AreaBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/AreaBrief.java).

## The type

The stored reading of one area: its source hash and the capped excerpt a model is shown when it asks for that area. The subject in long-term memory is `architecture:<url>#<areaId>`.

Public surface:

- `AreaBrief(String url, String id, String sourceHash, String text)`
- `String stored()`: The proposition text: the fields, then a line `---`, then the excerpt.
- `static AreaBrief parse(String stored)`: The brief `stored()` wrote.

## Training

1. What is `AreaBrief` responsible for?
2. Which methods does `AreaBrief` expose?
3. Which project types use `AreaBrief`?

### Answers

1. The stored reading of one area: its source hash and the capped excerpt a model is shown when it asks for that area.
2. `stored`, `parse`.
3. [ArchitectureLayout](ArchitectureLayout.md), [ArchitectureMemory](../../adapter/readiness/ArchitectureMemory.md) and [ArchitectureSurveys](../../adapter/readiness/ArchitectureSurveys.md).
