# FactoryApplication

Package `com.davidparry.factory`. Source: [factory-app/src/main/java/com/davidparry/factory/FactoryApplication.java](../../factory-app/src/main/java/com/davidparry/factory/FactoryApplication.java).

## The type

The Spring Boot entry point: `main` starts the factory from the configuration classes found under `com.davidparry.factory` and the auto-configuration of each packaged backend module. Spring AI's chat memory is excluded here rather than in `spring.autoconfigure.exclude`, which a profile replaces as a whole: a run keeps its history on its Embabel blackboard, so nothing reads it. It is named rather than referenced because no starter the factory packages brings it, and a dependency that adds it back must not turn it on.

Annotations: `@SpringBootApplication(excludeName = FactoryApplication.CHAT_MEMORY)`.

Public surface:

- `static void main(String[] args)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. FactoryApplication uses `SpringApplication` in this file.

## Training

1. What is `FactoryApplication` responsible for?
2. Which methods does `FactoryApplication` expose?
3. What does the test `everyProviderIsAvailableSimultaneously` cover?

### Answers

1. The Spring Boot entry point: `main` starts the factory from the configuration classes found under `com.davidparry.factory` and the auto-configuration of each packaged backend module.
2. `main`.
3. `everyProviderIsAvailableSimultaneously` in [factory-app/src/test/java/com/davidparry/factory/FactoryApplicationTest.java](../../factory-app/src/test/java/com/davidparry/factory/FactoryApplicationTest.java): Every provider builds its models together, without Anthropic or Ollama needing to be reachable for the context to start, or modeljars loading a model. Other tests in that file: `theFactoryPassIsDeployedAndEveryPackLoaded`, `springAiChatMemoryIsNotConfiguredBecauseRunsRememberOnTheBlackboard`, `aCompletedRunLeavesWhatItLearnedInLongTermMemory`, `aPackagedModuleNoComponentUsesOpensNoConnection`, `onTheLocalProfileRunsAndContextsStayInTheProcess`, `theInfoEndpointNamesThePackagedModulesAndEachComponentsBackend`.
