# ModelJarsModule

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsModule.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsModule.java).

## The type

The modeljars module: a model provider, which runs models inside this JVM as Embabel LLM services, and the screen's decision service, which judges text sent to the factory the same way. It brings no Spring Boot auto-configuration of its own technology, so it has nothing for the filter to leave out.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-modeljars/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `ModelJarsModule` responsible for?
2. Which methods does `ModelJarsModule` expose?
3. What does the test `theModuleIsFoundOnTheClasspath` cover?

### Answers

1. The modeljars module: a model provider, which runs models inside this JVM as Embabel LLM services, and the screen's decision service, which judges text sent to the factory the same way.
2. `name`, `backends`.
3. `theModuleIsFoundOnTheClasspath` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsModuleTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsModuleTest.java) is the first test of `ModelJarsModule`. It exercises the behavior named by that method: the module is found on the classpath. Other tests in that file: `besidesBeingAModelProviderItServesTheScreenAndNothingElse`, `itHasNoBootAutoConfigurationToLeaveOut`, `itIsTheModuleTheProviderAsksToBePackaged`.
