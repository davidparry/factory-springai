# application-local.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-local.yml](../../../../factory-app/src/main/resources/application-local.yml).

## The file

In-memory adapters. No cloud SDK, no Docker. Used to run on this machine, and by the unit and Cucumber layers, which answer the model limits check from models/profiles.yml instead of asking a provider.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.cloud` = `local`
- `factory.canary`: Off on this machine, where its checks would spend the tokens of the one model a laptop runs. Bound to [CanaryProperties](../../config/CanaryProperties.md).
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
2. `factory.cloud`, `factory.canary`, `factory.prometheus`, `management.endpoint`.
3. [A2aServerIT](../suites/A2aServerIT.md), [AdminConfigTest](../../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminConfigTest.java), [AgentBenchSuite](../../../../factory-app/src/test/java/com/davidparry/factory/bench/AgentBenchSuite.java), [BackendBootIT](../suites/BackendBootIT.md), [ChuckSmokeE2EIT](../suites/ChuckSmokeE2EIT.md), [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [ConfiguredJudgeTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredJudgeTest.java), [CucumberSpringConfiguration](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/CucumberSpringConfiguration.java) and 10 more name it.
