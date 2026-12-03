# config/application.yml

Spring Boot test configuration in `factory-app`. Source: [factory-app/src/test/resources/config/application.yml](../../../../factory-app/src/test/resources/config/application.yml).

## The file

The tests script the Ollama judge: ScriptedModels holds scripts for Ollama and Anthropic only. So every test here runs the judge where the ollama-judge profile puts it, which also keeps them from downloading the in-JVM judge's weights. Spring reads this file over application.yml. A test of the configuration the application ships skips it with spring.config.location=classpath:/, as ConfiguredJudgeTest and ReviewModelJarsIT do.

Settings:

- `spring`
- `spring.config`
- `embabel`: Propositions are found by their words, so no boot downloads the embedding model into ~/.embabel/models.
- `embabel.agent`
- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.improvement`: bound to [ImprovementProperties](../../config/ImprovementProperties.md).
- `factory.admin`
- `factory.governance`: Queue and in-process starts in these tests name no owner of their own. Bound to [GovernanceProperties](../../config/GovernanceProperties.md).

## Training

1. What is `config/application.yml` for?
2. Which settings does `config/application.yml` set?
3. Which tests read `config/application.yml`?

### Answers

1. The tests script the Ollama judge: ScriptedModels holds scripts for Ollama and Anthropic only.
2. `spring.config`, `embabel.agent`, `factory.improvement`, `factory.admin`, `factory.governance`.
3. Every test in `factory-app/src/test` that starts the application reads it after `application.yml`, so its settings win: [AgentBenchSuite](../../../../factory-app/src/test/java/com/davidparry/factory/bench/AgentBenchSuite.java), [AgentWiringTest](../../../../factory-app/src/test/java/com/davidparry/factory/adapter/agent/AgentWiringTest.java), [CucumberSpringConfiguration](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/CucumberSpringConfiguration.java), [FactoryApplicationTest](../../../../factory-app/src/test/java/com/davidparry/factory/FactoryApplicationTest.java) and [PrometheusEndpointTest](../../../../factory-app/src/test/java/com/davidparry/factory/observability/PrometheusEndpointTest.java).
