# ModuleArchitecture

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/ModuleArchitecture.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/ModuleArchitecture.java).

## The type

The rules every technology module runs over its own classes. A module declares no domain classes, depends on no factory class but its own and core's, leaves Spring AI Agent to core, takes the time from the injected `Clock`, uses only what each domain module exposes, and declares beans only in auto-configurations that wait for a component to choose one of its backends, each bean that is one of core's types naming the components it serves; a model provider's support neither waits nor names a component, because it is built whenever its module is packaged. A module's architecture test imports only its own compiled classes, with `ThisModuleOnly`, and runs every rule here.

Public surface:

- `ArchRule declaresNoDomainClasses`: Because the domain belongs to core, so every backend runs the same rules.
- `ArchRule dependsOnNoOtherFactoryModule`: Because a module plugs into core's ports; reaching into another module would make packaging one require the other.
- `ArchRule readsTimeFromTheInjectedClock`: Because time comes from the Clock core injects, so tests decide what time it is.
- `ArchRule leavesTheAgentRuntimeToCore`: Because a run's engine is core's graph adapter, so a backend stores and sends what it is given and never drives a run.
- `ArchRule usesOnlyWhatEachDomainModuleExposes`
- `ArchRule autoConfigurationsWaitForTheirBackend`: Because a module on the classpath stays idle until a component names one of its backends, so one jar can carry every module. A model provider's support is built whenever its module is packaged, as core's providers' are, because settings and packs choose a provider per agent and no backend names it.
- `ArchRule onlyAutoConfigurationsDeclareBeans`: Because the application's component scan reaches every module's package, so a component or bean outside an auto-configuration would be built whichever backends are chosen.
- `ArchRule partAdaptersNameTheirPart`: Because a bean that is one of core's types is one component's adapter, so it is built only for the components that choose its backend; a provider's support serves models, not a component.

Nested class `ModuleArchitecture.ThisModuleOnly`: Imports only the classes the module under test compiles, not core's or any other jar's.

- `boolean includes(Location location)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **ArchUnit.** Architecture rules run as tests. A module's test picks its classes with @AnalyzeClasses and an ImportOption, and each @ArchTest field holds an ArchRule: what those classes may depend on, call or declare, and the reason a broken rule reports. ModuleArchitecture uses `DescribedPredicate` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ModuleArchitecture uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ModuleArchitecture uses `Bean` in this file.
- **Spring Modulith.** Only its annotations reach the runtime classpath: each domain package's package-info declares the package an application module with @ApplicationModule and names the modules it may depend on. DomainModulesTest verifies those declarations and draws docs/domain-modules.md from them. ModuleArchitecture uses `ApplicationModules` in this file.

## Training

1. What is `ModuleArchitecture` responsible for?
2. Which rules does `ModuleArchitecture` hold?
3. What does the test `aModuleKeepingTheRulesPassesThemAll` cover?

### Answers

1. The rules every technology module runs over its own classes.
2. `declaresNoDomainClasses`, `dependsOnNoOtherFactoryModule`, `readsTimeFromTheInjectedClock`, `leavesTheAgentRuntimeToCore`, `usesOnlyWhatEachDomainModuleExposes`, `autoConfigurationsWaitForTheirBackend`, `onlyAutoConfigurationsDeclareBeans`, `partAdaptersNameTheirPart`.
3. `aModuleKeepingTheRulesPassesThemAll` in [factory-test-contracts/src/test/java/com/davidparry/factory/contract/ModuleArchitectureTest.java](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/ModuleArchitectureTest.java) is the first test of `ModuleArchitecture`. It exercises the behavior named by that method: a module keeping the rules passes them all. Other tests in that file: `aDomainClassInAModuleIsRefused`, `reachingAFactoryClassOutsideTheModuleAndCoreIsRefused`, `readingTheSystemClockIsRefused`, `reachingARunsEngineFromAModuleIsRefused`, `anAutoConfigurationThatDoesNotWaitForItsBackendIsRefused`, `anAutoConfigurationBringingOnlyAModelProviderWaitsForNoBackend`, `aModelProvidersAutoConfigurationThatBuildsAnythingElseStillWaitsForItsBackend`, `aComponentOrBeanOutsideAnAutoConfigurationIsRefused`, `anAdapterBeanThatNamesNoComponentIsRefused`, `reachingIntoAnApplicationModulesInternalPackageIsRefused`, `aClassThatCannotBeLoadedIsNotCores`, `onlyTheModulesOwnCompiledClassesAreImported`, `theDomainModulesAreReadFromCoresOwnClassesOnly`.
