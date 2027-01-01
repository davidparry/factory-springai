# BackendCheck

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/BackendCheck.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/BackendCheck.java).

## The type

Stops startup when a setting names a backend no packaged module provides for its component, before any bean is built, so the failure names the setting rather than a bean nobody declared.

Public surface:

- `void setEnvironment(Environment environment)`
- `void setBeanClassLoader(ClassLoader classLoader)`
- `int getOrder()`
- `void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory)`
- `static void verify(BackendSelection selection, FactoryModules modules)`: Checks each backend `selection` names for a component against what `modules` provide for it.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. BackendCheck implements `BeanClassLoaderAware`.

## Training

1. What is `BackendCheck` responsible for?
2. Which methods does `BackendCheck` expose?
3. What does the test `backendsThePackagedModulesProvidePass` cover?

### Answers

1. Stops startup when a setting names a backend no packaged module provides for its component, before any bean is built, so the failure names the setting rather than a bean nobody declared.
2. `setEnvironment`, `setBeanClassLoader`, `getOrder`, `postProcessBeanFactory`, `verify`.
3. `backendsThePackagedModulesProvidePass` in [factory-core/src/test/java/com/davidparry/factory/backend/BackendCheckTest.java](../../../factory-core/src/test/java/com/davidparry/factory/backend/BackendCheckTest.java) is the first test of `BackendCheck`. It exercises the behavior named by that method: backends the packaged modules provide pass. Other tests in that file: `aBackendNoModuleProvidesNamesTheModuleToBuildIn`, `aBackendFromAModuleWithAnotherNameNamesThatModule`, `aBackendPackagedForOtherComponentsSaysWhatItProvides`, `anUnpackagedPublisherIsNamedInTheEventsList`, `everySettingAtFaultIsReportedOnce`, `theCheckRunsBeforeEveryOtherPostProcessor`, `startupStopsBeforeAnyBeanIsBuilt`, `theFailureAnalysisIsTheSettingAndTheFix`, `theBeanFactoryCheckReadsTheEnvironmentAndTheClassLoader`.
