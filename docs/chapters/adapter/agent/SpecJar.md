# SpecJar

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecJar.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecJar.java).

## The type

The factory-spec-mcp jar as a file `java -jar` can start, from `factory.spec.jar`: a `classpath:` location, as the jar bundled in the application is, or a file path or `file:` URL. A jar on the classpath that is a file already is started where it is; one packed inside the application is copied out once, to a temporary file removed when the JVM exits. The location is resolved the first time a server starts, so a factory that never opens a catalog never looks.

Public surface:

- `String BUNDLED = "classpath:spec/factory-spec-mcp.jar"`: Where the application carries the jar its build bundles.
- `SpecJar(String location)`
- `String get()`: The jar's path, copied out of the application the first time it is asked for when it has to be.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. SpecJar uses `ClassPathResource` in this file.

## Training

1. What is `SpecJar` responsible for?
2. Which methods does `SpecJar` expose?
3. What does the test `aJarOnTheFileSystemIsStartedWhereItIs` cover?

### Answers

1. The factory-spec-mcp jar as a file `java -jar` can start, from `factory.spec.jar`: a `classpath:` location, as the jar bundled in the application is, or a file path or `file:` URL.
2. `get`.
3. `aJarOnTheFileSystemIsStartedWhereItIs` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecJarTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecJarTest.java) is the first test of `SpecJar`. It exercises the behavior named by that method: a jar on the file system is started where it is. Other tests in that file: `aJarThatIsNotThereIsRefusedWithWhereItWasLookedFor`, `noLocationIsTheJarTheApplicationBundles`, `aClasspathJarThatIsAFileIsStartedWhereItIs`, `aJarPackedInTheApplicationIsCopiedOutOnce`, `aJarThatCannotBeCopiedOutIsRefusedWithWhy`.
