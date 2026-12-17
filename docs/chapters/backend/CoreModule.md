# CoreModule

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/CoreModule.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/CoreModule.java).

## The type

The backends core provides with no module packaged: `memory` for the memory parts and spend, `local` for messages, archive and secrets, no event publisher, `phrases` for a screen that only looks for instruction overrides from its fixed list, and `memory` for the improvement replay and episodes.

Public surface:

- `String NAME = "core"`
- `String name()`
- `Set<String> backends(BackendComponent component)`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../factory-core/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `CoreModule` responsible for?
2. Which methods does `CoreModule` expose?
3. Which project types use `CoreModule`?

### Answers

1. The backends core provides with no module packaged: `memory` for the memory parts and spend, `local` for messages, archive and secrets, no event publisher, `phrases` for a screen that only looks for instruction overrides from its fixed list, and `memory` for the improvement replay and episodes.
2. `name`, `backends`.
3. [FactoryModules](FactoryModules.md) and [ModuleArchitecture](../contract/ModuleArchitecture.md).
