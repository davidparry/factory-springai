# factory-springai

Maven module `com.davidparry:factory-springai`, packaged as a pom. Source: [pom.xml](../../../pom.xml).

## The module

Guarded LLM factory with observability.

One reactor builds and tests every module, whatever factory-app packages. Core holds the domain, its ports and the in-memory adapters; each technology is a module under backends/.

Parent: `org.springframework.boot:spring-boot-starter-parent:4.2.0`.

Modules it builds: [factory-core](factory-core.md), [factory-test-contracts](factory-test-contracts.md), [factory-backends](factory-backends.md), [factory-app](factory-app.md), [factory-git-mcp](factory-git-mcp.md), [factory-client-mcp](factory-client-mcp.md) and [factory-spec-mcp](factory-spec-mcp.md).

Libraries: `org.springframework.boot:spring-boot-starter-test` (test). Every module it builds inherits these dependencies.

Versions it sets: `java.version` `25`, `tomcat.version` `11.0.29`, `guava.version` `33.7.2-jre`, `lz4-java.version` `1.11.4`, `snappy-java.version` `1.1.10.9`, `spring-ai.version` `2.1.0`, `spring-ai-agent.version` `0.8.0`, `a2a-sdk.version` `1.5.1.Final`, `commonmark.version` `0.33.0`, `greenmail.version` `2.1.15`, `testcontainers-floci.version` `2.17.0`, `aws-sdk.version` `2.31.50`, `google-cloud-firestore.version` `3.43.0`, `google-auth.version` `1.48.0`, `azure-cosmos.version` `4.83.0`, `cucumber.version` `8.0.4`, `archunit.version` `1.5.1`, `datafaker.version` `3.0.0`, `spring-modulith.version` `2.2.0`, `modeljars.version` `0.1.81`, `models-spring-ai.version` `0.5.23`, `maven-compiler-plugin.version` `3.16.0`, `maven-install-plugin.version` `3.2.0`, `maven-deploy-plugin.version` `3.2.0`, `spotbugs-maven-plugin.version` `4.10.5.0`, `jacoco.version` `0.8.16`, `exec-maven-plugin.version` `3.7.0`, `maven-surefire.version` `3.6.1` and `maven-failsafe.version` `3.6.1`.

`.java-version`, beside this POM, names the JDK: `25.0.5`.

Profiles:

- `unit-tests-skipped`, active when `-DskipTests=true`: -DskipTests skips only the unit tests, so the coverage left is the integration tests' alone, which is not what the floors measure: the backend floors and factory-app's gate skip too.
- `e2e`: E2E runs the app, with a real Prometheus scraping it, on one stack of backends: -Dstack names one of E2EStack's stacks (default aws), and E2EStack starts the Floci emulators and engine containers that stack selects.
- `ollama`: Live review on real models in the local Ollama runtime.
- `modeljars`: The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.
- `anthropic`: Smoke test of the design model on Anthropic's API.

Plugins:

- `maven-compiler-plugin`: javac -Xlint on every module.
- `build-helper-maven-plugin`: Integration tests live in src/integration, apart from the unit tests in src/test, in every module.
- `maven-surefire-plugin`: Unit tests and the Cucumber suite, from src/test.
- `maven-failsafe-plugin`: Integration tests, from src/integration.
- `jacoco-maven-plugin`
- `maven-dependency-plugin`: Unused declared and used undeclared dependencies, at verify.
- `spotbugs-maven-plugin`: SpotBugs on main classes.

## Training

1. What does the `factory-springai` module hold?
2. Which modules does `factory-springai` build?
3. Which profiles does `factory-springai` define?

### Answers

1. Guarded LLM factory with observability.
2. `factory-core`, `factory-test-contracts`, `factory-backends`, `factory-app`, `factory-git-mcp`, `factory-client-mcp`, `factory-spec-mcp`.
3. `unit-tests-skipped`, `e2e`, `ollama`, `modeljars`, `anthropic`.
