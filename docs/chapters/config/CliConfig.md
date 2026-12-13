# CliConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/CliConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/CliConfig.java).

## The type

The command tool. Each session gets its own server, rooted at `factory.sandbox.root` plus the server session id, when `factory.cli.command` and `factory.cli.jar` are set.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `SessionCliTools sessionCliTools(String sandbox, String command, String jar)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. CliConfig uses `Value` in this file.

## Training

1. What is `CliConfig` responsible for?
2. Which beans does `CliConfig` define?
3. What does the test `theBeanStartsAnUnconfiguredSessionWhenTheJarIsBlank` cover?

### Answers

1. The command tool.
2. `sessionCliTools`.
3. `theBeanStartsAnUnconfiguredSessionWhenTheJarIsBlank` in [factory-core/src/test/java/com/davidparry/factory/config/CliConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/CliConfigTest.java) is the first test of `CliConfig`. It exercises the behavior named by that method: the bean starts an unconfigured session when the jar is blank.
