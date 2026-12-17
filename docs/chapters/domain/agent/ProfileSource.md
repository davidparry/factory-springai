# ProfileSource

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ProfileSource.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ProfileSource.java).

## The type

The rules one profile file holds, such as the factory defaults or a project's overlay.

Public surface:

- `ProfileSource(String name, List<ProfileRule> rules)`
- `static ProfileSource empty(String name)`: A source without rules.

## Training

1. What is `ProfileSource` responsible for?
2. Which methods does `ProfileSource` expose?
3. Which project types use `ProfileSource`?

### Answers

1. The rules one profile file holds, such as the factory defaults or a project's overlay.
2. `empty`.
3. [ClasspathProfileLoader](../../adapter/agent/ClasspathProfileLoader.md) and [ProfileCompiler](ProfileCompiler.md).
