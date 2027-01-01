# config/application.yml

Spring Boot test configuration in `factory-app`. Source: [factory-app/src/test/resources/config/application.yml](../../../../factory-app/src/test/resources/config/application.yml).

## The file

The tests script the Ollama judge: ScriptedModels holds scripts for Ollama and Anthropic only. So every test here runs the judge where the ollama-judge profile puts it, which also keeps them from downloading the in-JVM judge's weights. Spring reads this file over application.yml. A test of the configuration the application ships skips it with spring.config.location=classpath:/, as ConfiguredJudgeTest and ReviewModelJarsIT do.

Settings:

- `spring`
- `spring.config`
- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.improvement`: bound to [ImprovementProperties](../../config/ImprovementProperties.md).
- `factory.assurance`
- `factory.canary`: The canary's checks would take the scripted replies of the run under test; ReadinessCanaryTest checks it on its own, and CloudFoundryProfileTest that the application turns it on. Bound to [CanaryProperties](../../config/CanaryProperties.md).
- `factory.admin`
- `factory.governance`: Queue and in-process starts in these tests name no owner of their own. Bound to [GovernanceProperties](../../config/GovernanceProperties.md).
- `factory.requirements`
- `factory.models`: bound to [ModelsProperties](../../config/ModelsProperties.md).
- `factory.models.review`: ScriptedModels holds Anthropic and Ollama only.

## Training

1. What is `config/application.yml` for?
2. Which settings does `config/application.yml` set?
3. Which tests read `config/application.yml`?

### Answers

1. The tests script the Ollama judge: ScriptedModels holds scripts for Ollama and Anthropic only.
2. `spring.config`, `factory.improvement`, `factory.assurance`, `factory.canary`, `factory.admin`, `factory.governance`, `factory.requirements`, `factory.models`.
3. Every test in `factory-app/src/test` that starts the application reads it after `application.yml`, so its settings win: [AgentBenchSuite](../../../../factory-app/src/test/java/com/davidparry/factory/bench/AgentBenchSuite.java), [AgentWiringTest](../../../../factory-app/src/test/java/com/davidparry/factory/adapter/agent/AgentWiringTest.java), [CucumberSpringConfiguration](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/CucumberSpringConfiguration.java), [FactoryApplicationTest](../../../../factory-app/src/test/java/com/davidparry/factory/FactoryApplicationTest.java) and [PrometheusEndpointTest](../../../../factory-app/src/test/java/com/davidparry/factory/observability/PrometheusEndpointTest.java).
