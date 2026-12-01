# application-local.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-local.yml](../../../../factory-app/src/main/resources/application-local.yml).

## The file

In-memory adapters. No cloud SDK, no Docker. Used to run on this machine, and by the unit and Cucumber layers, which answer the model limits check from models/profiles.yml instead of asking a provider.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.cloud` = `local`
- `factory.prometheus`
- `factory.prometheus.url` = `${FACTORY_PROMETHEUS_URL:http://127.0.0.1:9090}`: The Cloud Foundry laptop stack stores samples and alerts here, and the Prometheus tab reads them.
- `management`
- `management.endpoint`

## Training

1. What is `application-local.yml` for?
2. Which settings does `application-local.yml` set?
3. Which tests run with the `local` profile?

### Answers

1. In-memory adapters.
2. `factory.cloud`, `factory.prometheus`, `management.endpoint`.
3. [AgentBenchSuite](../../../../factory-app/src/test/java/com/davidparry/factory/bench/AgentBenchSuite.java), [BackendBootIT](../suites/BackendBootIT.md), [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [CucumberSpringConfiguration](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/CucumberSpringConfiguration.java), [DisabledModelOllamaIT](../suites/DisabledModelOllamaIT.md), [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java), [FactoryStackE2EIT](../suites/FactoryStackE2EIT.md), [JdbcProfileIT](../suites/JdbcProfileIT.md) and 6 more name it.
