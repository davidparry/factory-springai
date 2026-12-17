# MemoryScope

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryScope.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryScope.java).

## The type

Whose memory a record is, derived on the server and never taken from a request: the tenant and the factory from `factory.memory.scope.*`, the project from `factory.requirements.project`, and the repository the run read, when its start named one. The factory serves one tenant, so the first three are fixed for an instance; records carry them so that memory kept apart today stays apart once several share a store.

Public surface:

- `MemoryScope(String tenant, String factory, String project, String repository)`
- `MemoryScope withRepository(String repository)`: The same scope for a run that read `repository`, or none when it is blank.
- `boolean sharesProject(MemoryScope other)`: Whether `other` is the same tenant, factory and project, whatever repository either read.

## Training

1. What is `MemoryScope` responsible for?
2. Which methods does `MemoryScope` expose?
3. What does the test `twoScopesShareAProjectWhenTheirTenantFactoryAndProjectMatch` cover?

### Answers

1. Whose memory a record is, derived on the server and never taken from a request: the tenant and the factory from `factory.memory.scope.*`, the project from `factory.requirements.project`, and the repository the run read, when its start named one.
2. `withRepository`, `sharesProject`.
3. `twoScopesShareAProjectWhenTheirTenantFactoryAndProjectMatch` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryScopeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryScopeTest.java): The repository a run read keeps no memory apart; a tenant, a factory or a project does. Other tests in that file: `aScopeNamesItsTenantFactoryAndProjectAndARepositoryOnlyWhenOneWasRead`, `aScopeNeedsATenantAFactoryAndAProject`.
