# factory-core

Maven module `com.davidparry:factory-core`, packaged as a jar. Source: [factory-core/pom.xml](../../../factory-core/pom.xml).

## The module

Domain, ports, in-memory adapters, agents and model routing.

Parent: [factory-springai](factory-springai.md).

Libraries: `org.springframework.boot:spring-boot-starter-web`, `org.springframework.boot:spring-boot-starter-actuator`, `io.micrometer:micrometer-registry-prometheus`, `org.springframework.ai:spring-ai-starter-model-openai`, `org.springframework.ai:spring-ai-starter-model-anthropic`, `org.springframework.ai:spring-ai-starter-model-ollama`, `org.springframework.ai:spring-ai-starter-mcp-client`, `org.springframework.experimental.ai:spring-ai-agent`, `org.springframework.experimental.ai:spring-ai-agent-checkpoint`, `org.springframework.modulith:spring-modulith-api`, `org.commonmark:commonmark`, `org.springframework.boot:spring-boot-starter-mail`, `com.tngtech.archunit:archunit-junit5` (test), `tools.jackson.dataformat:jackson-dataformat-yaml` (test), `org.springframework.modulith:spring-modulith-core` (test) and `com.icegreen:greenmail-junit5` (test).

Packages:

- [`com.davidparry.factory.adapter.agent`](../adapter/agent/AgentComposer.md), in Adapter: agents and Spring AI: 61 types
- [`com.davidparry.factory.adapter.archive`](../adapter/archive/ObjectRunArchive.md), in Adapter: run archive: 2 types
- [`com.davidparry.factory.adapter.assurance`](../adapter/assurance/Assurance.md), in Adapter: assurance: 8 types
- [`com.davidparry.factory.adapter.events`](../adapter/events/BoardEvent.md), in Adapter: board events: 3 types
- [`com.davidparry.factory.adapter.graph`](../adapter/graph/AssuranceSteps.md), in Adapter: Spring AI Agent graphs: 25 types
- [`com.davidparry.factory.adapter.human`](../adapter/human/AnswerForm.md), in Adapter: asking a person: 22 types
- [`com.davidparry.factory.adapter.improvement`](../adapter/improvement/GitHubChangePublisher.md), in Adapter: improvement: 11 types
- [`com.davidparry.factory.adapter.llm`](../adapter/llm/AgentCostBudget.md), in Adapter: models and budgets: 42 types
- [`com.davidparry.factory.adapter.memory`](../adapter/memory/BoardPassLocks.md), in Adapter: board storage: 12 types
- [`com.davidparry.factory.adapter.messages`](../adapter/messages/InMemoryRunIntake.md), in Adapter: run messages: 9 types
- [`com.davidparry.factory.adapter.readiness`](../adapter/readiness/ApplicationSources.md), in Adapter: accepted requirements: 12 types
- [`com.davidparry.factory.adapter.secrets`](../adapter/secrets/EnvSecretSource.md), in Adapter: secrets: 3 types
- [`com.davidparry.factory.adapter.yaml`](../adapter/yaml/YamlBinding.md), in Adapter: YAML: 1 type
- [`com.davidparry.factory.backend`](../backend/BackendAutoConfigurationFilter.md), in Backend selection: 13 types
- [`com.davidparry.factory.config`](../config/AgentConfig.md), in Configuration: 33 types
- [`com.davidparry.factory.domain`](../domain/package-info.md), in Domain: 0 types
- [`com.davidparry.factory.domain.agent`](../domain/agent/package-info.md), in Domain: agents: 74 types
- [`com.davidparry.factory.domain.assurance`](../domain/assurance/package-info.md), in Domain: assurance: 22 types
- [`com.davidparry.factory.domain.delivery`](../domain/delivery/package-info.md), in Domain: delivery: 7 types
- [`com.davidparry.factory.domain.design`](../domain/design/package-info.md), in Domain: design: 21 types
- [`com.davidparry.factory.domain.episodic`](../domain/episodic/package-info.md), in Domain: episodes: 7 types
- [`com.davidparry.factory.domain.improvement`](../domain/improvement/package-info.md), in Domain: improvement: 15 types
- [`com.davidparry.factory.domain.longterm`](../domain/longterm/package-info.md), in Domain: long-term memory: 22 types
- [`com.davidparry.factory.domain.memory`](../domain/memory/package-info.md), in Domain: board: 35 types
- [`com.davidparry.factory.domain.model`](../domain/model/package-info.md), in Domain: models: 6 types
- [`com.davidparry.factory.domain.readiness`](../domain/readiness/package-info.md), in Domain: readiness: 29 types
- [`com.davidparry.factory.domain.route`](../domain/route/package-info.md), in Domain: routes: 2 types
- [`com.davidparry.factory.domain.run`](../domain/run/package-info.md), in Domain: runs: 55 types
- [`com.davidparry.factory.domain.testing`](../domain/testing/package-info.md), in Domain: testing: 17 types
- [`com.davidparry.factory.observability`](../observability/AppMeters.md), in Observability: 9 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../factory-core/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [CoreModule](../backend/CoreModule.md), a `FactoryModule` service.
- [`META-INF/spring.factories`](../../../factory-core/src/main/resources/META-INF/spring.factories): [BackendAutoConfigurationFilter](../backend/BackendAutoConfigurationFilter.md), an `AutoConfigurationImportFilter`.
- [`META-INF/spring.factories`](../../../factory-core/src/main/resources/META-INF/spring.factories): [BackendNotPackagedFailureAnalyzer](../backend/BackendNotPackagedFailureAnalyzer.md), a `FailureAnalyzer`.

Files:

- [`src/main/resources/golden/readiness/needs-clarification.json`](../../../factory-core/src/main/resources/golden/readiness/needs-clarification.json): Read by [GoldenSet](../adapter/agent/GoldenSet.md).
- [`src/main/resources/golden/readiness/ready-cited.json`](../../../factory-core/src/main/resources/golden/readiness/ready-cited.json): Read by [GoldenCases](../../../factory-core/src/test/java/com/davidparry/factory/golden/GoldenCases.java) and [GoldenSet](../adapter/agent/GoldenSet.md).
- [`src/main/resources/models/profiles.yml`](../files/configuration/models-profiles-yml.md): What each model can hold and accept.
- [`src/main/resources/profiles/factory.yml`](../../../factory-core/src/main/resources/profiles/factory.yml): The factory's profile: the rules every project's agents keep. Read by [AgentComposerTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentComposerTest.java), [ClasspathAgentPackLoaderTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ClasspathAgentPackLoaderTest.java), [ClasspathProfileLoader](../adapter/agent/ClasspathProfileLoader.md), [ClasspathProfileLoaderTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ClasspathProfileLoaderTest.java), [PackAgentFactoryTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentFactoryTest.java), [ProfileCompilerTest](../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ProfileCompilerTest.java), [ProfileConfig](../config/ProfileConfig.md), [ProfileRuleTest](../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ProfileRuleTest.java) and 2 more.
- [`src/test/resources/archunit.properties`](../../../factory-core/src/test/resources/archunit.properties): ArchUnit's settings for factory-core's architecture tests.
- [`src/test/resources/golden/broken/unknown-status.json`](../../../factory-core/src/test/resources/golden/broken/unknown-status.json): Read by [GoldenSetTest](../../../factory-core/src/test/java/com/davidparry/factory/golden/GoldenSetTest.java).
- [`src/test/resources/golden/design/cites-ac.json`](../../../factory-core/src/test/resources/golden/design/cites-ac.json): Read by [DesignGoldenTest](../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignGoldenTest.java).
- [`src/test/resources/golden/design/unknown-id.json`](../../../factory-core/src/test/resources/golden/design/unknown-id.json): Read by [DesignGoldenTest](../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignGoldenTest.java).
- [`src/test/resources/profiles/projects/ledger.yml`](../../../factory-core/src/test/resources/profiles/projects/ledger.yml): A project overlay for the tests: the ledger project's technical design states money its own way. Read by [ProfileCompilerTest](../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ProfileCompilerTest.java).
- Agent packs: [architecture.delivery-review](../agents/architecture.delivery-review.md), [architecture.design-review](../agents/architecture.design-review.md), [architecture.review](../agents/architecture.review.md), [architecture.select](../agents/architecture.select.md), [architecture.survey](../agents/architecture.survey.md), [design-components](../agents/design-components.md), [design.risks](../agents/design.risks.md), [design.task-plan](../agents/design.task-plan.md), [design.technical](../agents/design.technical.md), [development.implement](../agents/development.implement.md), [development.validate](../agents/development.validate.md), [improvement.draft](../agents/improvement.draft.md), [improvement.review](../agents/improvement.review.md), [improvement.triage](../agents/improvement.triage.md), [memory-selector](../agents/memory-selector.md), [quality.judge](../agents/quality.judge.md), [readiness](../agents/readiness.md), [requirements.catalog](../agents/requirements.catalog.md), [security.review](../agents/security.review.md), [tests.red-review](../agents/tests.red-review.md), [tests.scenarios](../agents/tests.scenarios.md), [tests.setup](../agents/tests.setup.md), [tests.unit](../agents/tests.unit.md) and [traceability](../agents/traceability.md).

Test sources: 440 files under `src/test/java` and 0 under `src/integration/java`.

Plugins:

- `maven-surefire-plugin`: DomainModulesTest writes or checks docs/domain-modules.md, as factory-app does the chapters.
- `maven-jar-plugin`: The scripted models, fixtures and golden cases, for the app's context tests and E2E.

## Training

1. What does the `factory-core` module hold?
2. Which project modules does `factory-core` use?
3. How does `factory-core` register its classes?

### Answers

1. Domain, ports, in-memory adapters, agents and model routing.
2. None. It uses libraries only.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `CoreModule`; `META-INF/spring.factories` names `BackendAutoConfigurationFilter`; `META-INF/spring.factories` names `BackendNotPackagedFailureAnalyzer`.
