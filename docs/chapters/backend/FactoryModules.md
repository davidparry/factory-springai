# FactoryModules

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/FactoryModules.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/FactoryModules.java).

## The type

The modules packaged with the application, core first and the rest by name.

Public surface:

- `static FactoryModules load(ClassLoader classLoader)`: Every module listed in `META-INF/services` on `classLoader`'s classpath.
- `static FactoryModules of(FactoryModule... modules)`
- `List<FactoryModule> all()`
- `List<String> names()`: The packaged technology modules' names; core is always there, so it is left out.
- `Set<String> backends(BackendComponent component)`: Every backend some module provides for `component`.
- `boolean provides(BackendComponent component, String backend)`
- `Set<BackendComponent> components(String backend)`: The components some module provides `backend` for; empty when no module knows it.
- `boolean wanted(String autoConfiguration, Set<String> inUse)`: Whether `autoConfiguration` should run: it belongs to no module, or to one with a backend in `inUse`.

## Training

1. What is `FactoryModules` responsible for?
2. Which methods does `FactoryModules` expose?
3. What does the test `coreComesFirstAndIsLeftOutOfTheNames` cover?

### Answers

1. The modules packaged with the application, core first and the rest by name.
2. `load`, `of`, `all`, `names`, `backends`, `provides`, `components`, `wanted`.
3. `coreComesFirstAndIsLeftOutOfTheNames` in [factory-core/src/test/java/com/davidparry/factory/backend/FactoryModulesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/backend/FactoryModulesTest.java) is the first test of `FactoryModules`. It exercises the behavior named by that method: core comes first and is left out of the names. Other tests in that file: `theClasspathPackagesCore`, `eachComponentCollectsTheBackendsEveryModuleProvides`, `anOwnedAutoConfigurationRunsOnlyWhileItsModuleIsUsed`.
