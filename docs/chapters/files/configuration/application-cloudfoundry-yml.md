# application-cloudfoundry.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-cloudfoundry.yml](../../../../factory-app/src/main/resources/application-cloudfoundry.yml).

## The file

The app on Cloud Foundry, on GCP, Azure, AWS, or the laptop. Activate it after jdbc and redis (SPRING\_PROFILES\_ACTIVE=jdbc,redis,cloudfoundry) so its connections replace theirs. Spring Boot reads the service bindings from VCAP\_SERVICES into vcap.services.\<instance>.credentials.\*, by instance name. All six are user-provided: factory-db (hostname, port, dbname, username, password, sslmode, sslrootcert), factory-redis (uri, ssl, tls.ca), factory-kafka (bootstrap-servers, username and password, or the provider's sasl-jaas-config), factory-llm (anthropic-api-key, openai-api-key), factory-ollama (url) and factory-admin (token, runs-token). Without the database, Redis or Kafka binding, startup fails naming the missing value; without a model binding, the key falls back to the environment variable application.yml reads; without factory-admin, startup stops unless FACTORY\_ADMIN\_TOKEN and FACTORY\_RUNS\_TOKEN are set. ops/cloudfoundry/local runs this profile on a laptop with a local copy of the bindings. docs/cloud-foundry.md covers both.

Settings:

- `server`
- `server.port` = `${PORT:8080}`
- `spring`
- `spring.datasource`
- `spring.datasource.url`: TLS, verified against the binding's sslrootcert, the first certificate if it holds several.
- `spring.data`
- `spring.ssl`
- `spring.kafka`
- `spring.ai`
- `spring.lifecycle`
- `spring.lifecycle.timeout-per-shutdown-phase` = `8s`: Cloud Foundry kills the process 10 seconds after asking it to stop.
- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.admin`: The admin API's bearer token, which create-services.sh makes.
- `factory.runs`: The run API's bearer token, from the same binding. Bound to [RunProperties](../../config/RunProperties.md).
- `factory.spend`: Every instance counts spend against the same budgets, and work arrives on Kafka.
- `factory.messages`
- `factory.models`: bound to [ModelsProperties](../../config/ModelsProperties.md).
- `factory.models.decision`: The judge stays on the factory-ollama binding, as the ollama-judge profile has it, until the in-JVM judge's speed and memory are weighed against an instance's.
- `factory.models.agents`: The catalog step's longer reply and wider window, and the test setup step's wider window, as the ollama-judge profile has them.
- `factory.screen`: The screen looks only for phrases: its model runs in the module the deploy builds leave out. Bound to [ModelJarsScreenProperties](../../adapter/modeljars/ModelJarsScreenProperties.md).
- `factory.hitl`: The manifest sets the page's public route; on the laptop it is compose.yaml's nginx. Bound to [HitlProperties](../../config/HitlProperties.md).
- `factory.tests`: The buildpack ships a JRE, with no compiler or build tool, so no spec server runs a test here: the unit step's run is unverified, and a person confirms the tests.
- `management`
- `management.endpoint`
- `logging`
- `logging.structured`

## Training

1. What is `application-cloudfoundry.yml` for?
2. Which settings does `application-cloudfoundry.yml` set?
3. Which tests run with the `cloudfoundry` profile?

### Answers

1. The app on Cloud Foundry, on GCP, Azure, AWS, or the laptop.
2. `server.port`, `spring.datasource`, `spring.data`, `spring.ssl`, `spring.kafka`, `spring.ai`, `spring.lifecycle`, `factory.admin`, `factory.runs`, `factory.spend`, `factory.messages`, `factory.models`, `factory.screen`, `factory.hitl`, `factory.tests`, `management.endpoint` and 1 more.
3. [BackendBootIT](../suites/BackendBootIT.md), [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java) and [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
