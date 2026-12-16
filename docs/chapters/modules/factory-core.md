# factory-core

Maven module `com.davidparry:factory-core`, packaged as a jar. Source: [factory-core/pom.xml](../../../factory-core/pom.xml).

## The module

Domain, ports, in-memory adapters and the Embabel agents every run executes on.

Parent: [factory-springai](factory-springai.md).

Libraries: `org.springframework.boot:spring-boot-starter-web`, `org.springframework.boot:spring-boot-starter-actuator`, `io.micrometer:micrometer-registry-prometheus`, `com.embabel.agent:embabel-agent-starter`, `com.embabel.agent:embabel-agent-starter-observability`, `com.embabel.agent:embabel-agent-anthropic`, `com.embabel.agent:embabel-agent-openai`, `org.springframework.ai:spring-ai-ollama`, `org.springframework.boot:spring-boot-starter-restclient`, `com.embabel.dice:dice`, `com.embabel.agent:embabel-agent-rag-core`, `com.embabel.agent:embabel-agent-starter-onnx`, `org.springframework.boot:spring-boot-starter-validation`, `org.springframework.modulith:spring-modulith-api`, `org.commonmark:commonmark`, `org.springframework.boot:spring-boot-starter-mail`, `io.projectreactor:reactor-test` (test), `com.tngtech.archunit:archunit-junit5` (test), `org.springframework.modulith:spring-modulith-core` (test) and `com.icegreen:greenmail-junit5` (test).

Packages:

- [`com.davidparry.factory.adapter.archive`](../adapter/archive/ObjectRunArchive.md), in Adapter: run archive: 2 types
- [`com.davidparry.factory.adapter.events`](../adapter/events/BoardEvent.md), in Adapter: board events: 3 types
- [`com.davidparry.factory.adapter.human`](../adapter/human/AnswerForm.md), in Adapter: asking a person: 22 types
- [`com.davidparry.factory.adapter.improvement`](../adapter/improvement/AgentImprovementWorkflow.md), in Adapter: improvement: 13 types
- [`com.davidparry.factory.adapter.llm`](../adapter/llm/AgentCostBudget.md), in Adapter: models and budgets: 23 types
- [`com.davidparry.factory.adapter.longterm`](../adapter/longterm/AnswerProposer.md), in Adapter: long-term memory on DICE: 10 types
- [`com.davidparry.factory.adapter.memory`](../adapter/memory/CheckedContexts.md), in Adapter: run snapshots and contexts: 10 types
- [`com.davidparry.factory.adapter.messages`](../adapter/messages/InMemoryRunIntake.md), in Adapter: run messages: 10 types
- [`com.davidparry.factory.adapter.pass`](../adapter/pass/AgentPack.md), in Adapter: the factory pass on Embabel: 36 types
- [`com.davidparry.factory.adapter.screen`](../adapter/screen/InputScreen.md), in Adapter: the input screen: 3 types
- [`com.davidparry.factory.adapter.secrets`](../adapter/secrets/EnvSecretSource.md), in Adapter: secrets: 3 types
- [`com.davidparry.factory.adapter.tools`](../adapter/tools/BoardTools.md), in Adapter: tools: 7 types
- [`com.davidparry.factory.adapter.yaml`](../adapter/yaml/YamlBinding.md), in Adapter: YAML: 1 type
- [`com.davidparry.factory.backend`](../backend/BackendAutoConfigurationFilter.md), in Backend selection: 13 types
- [`com.davidparry.factory.config`](../config/BackendConfig.md), in Configuration: 17 types
- [`com.davidparry.factory.domain`](../domain/package-info.md), in Domain: 0 types
- [`com.davidparry.factory.domain.agent`](../domain/agent/package-info.md), in Domain: agents: 17 types
- [`com.davidparry.factory.domain.design`](../domain/design/package-info.md), in Domain: design: 15 types
- [`com.davidparry.factory.domain.improvement`](../domain/improvement/package-info.md), in Domain: improvement: 12 types
- [`com.davidparry.factory.domain.memory`](../domain/memory/package-info.md), in Domain: work and context ids: 3 types
- [`com.davidparry.factory.domain.readiness`](../domain/readiness/package-info.md), in Domain: readiness: 5 types
- [`com.davidparry.factory.domain.run`](../domain/run/package-info.md), in Domain: runs: 27 types
- [`com.davidparry.factory.observability`](../observability/AppMeters.md), in Observability: 5 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../factory-core/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [CoreModule](../backend/CoreModule.md), a `FactoryModule` service.
- [`META-INF/services/jakarta.validation.ConstraintValidator`](../../../factory-core/src/main/resources/META-INF/services/jakarta.validation.ConstraintValidator): [DesignChecks.Cites](../adapter/pass/DesignChecks.md), [DesignChecks.Traces](../adapter/pass/DesignChecks.md), [DesignChecks.Covers](../adapter/pass/DesignChecks.md) and [DesignChecks.Fits](../adapter/pass/DesignChecks.md), each a `ConstraintValidator` service.
- [`META-INF/spring.factories`](../../../factory-core/src/main/resources/META-INF/spring.factories): [BackendAutoConfigurationFilter](../backend/BackendAutoConfigurationFilter.md), an `AutoConfigurationImportFilter`.
- [`META-INF/spring.factories`](../../../factory-core/src/main/resources/META-INF/spring.factories): [BackendNotPackagedFailureAnalyzer](../backend/BackendNotPackagedFailureAnalyzer.md), a `FailureAnalyzer`.

Files:

- [`src/main/resources/prompts/design.components.jinja`](../../../factory-core/src/main/resources/prompts/design.components.jinja): Read by [AdminControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminControllerTest.java), [AdminPreview](../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminPreview.java), [GitHubChangePublisherTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java), [ImprovementAgentTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementAgentTest.java), [ImprovementStepsTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementStepsTest.java), [ImprovementWorkerTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementWorkerTest.java), [agent.md](../../../factory-core/src/main/resources/agents/design-components/agent.md), [outside-pack-redraft.json](../../../factory-app/src/test/resources/agent-bench/improvement.draft/cases/outside-pack-redraft.json) and 1 more.
- [`src/main/resources/prompts/design.risks.jinja`](../../../factory-core/src/main/resources/prompts/design.risks.jinja): Read by [agent.md](../../../factory-core/src/main/resources/agents/design.risks/agent.md).
- [`src/main/resources/prompts/design.task-plan.jinja`](../../../factory-core/src/main/resources/prompts/design.task-plan.jinja): Read by [agent.md](../../../factory-core/src/main/resources/agents/design.task-plan/agent.md).
- [`src/main/resources/prompts/design.technical.jinja`](../../../factory-core/src/main/resources/prompts/design.technical.jinja): Read by [agent.md](../../../factory-core/src/main/resources/agents/design.technical/agent.md).
- [`src/main/resources/prompts/improvement.draft.jinja`](../../../factory-core/src/main/resources/prompts/improvement.draft.jinja): Read by [agent.md](../../../factory-core/src/main/resources/agents/improvement.draft/agent.md).
- [`src/main/resources/prompts/improvement.review.jinja`](../../../factory-core/src/main/resources/prompts/improvement.review.jinja): Read by [agent.md](../../../factory-core/src/main/resources/agents/improvement.review/agent.md).
- [`src/main/resources/prompts/improvement.triage.jinja`](../../../factory-core/src/main/resources/prompts/improvement.triage.jinja): Read by [agent.md](../../../factory-core/src/main/resources/agents/improvement.triage/agent.md).
- [`src/main/resources/prompts/readiness.jinja`](../../../factory-core/src/main/resources/prompts/readiness.jinja): Read by [AdminControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminControllerTest.java), [GitHubChangePublisherTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java), [ImprovementWorkerTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementWorkerTest.java), [LocalChangeBackfillTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/LocalChangeBackfillTest.java), [LocalChangeBranchTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/LocalChangeBranchTest.java), [accept-readiness-citation-fix.json](../../../factory-app/src/test/resources/agent-bench/improvement.review/cases/accept-readiness-citation-fix.json), [agent.md](../../../factory-core/src/main/resources/agents/readiness/agent.md), [improvement.draft.jinja](../../../factory-core/src/main/resources/prompts/improvement.draft.jinja) and 5 more.
- [`src/main/resources/prompts/readiness.system.jinja`](../../../factory-core/src/main/resources/prompts/readiness.system.jinja): Read by [agent.md](../../../factory-core/src/main/resources/agents/readiness/agent.md).
- [`src/main/resources/prompts/traceability.jinja`](../../../factory-core/src/main/resources/prompts/traceability.jinja): Read by [agent.md](../../../factory-core/src/main/resources/agents/traceability/agent.md).
- [`src/test/resources/applications/ledger/pom.xml`](../../../factory-core/src/test/resources/applications/ledger/pom.xml): Read by [ApplicationSources](../adapter/pass/ApplicationSources.md), [ApplicationSourcesTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/ApplicationSourcesTest.java), [ImprovementAgentTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementAgentTest.java), [PassReplies](../../../factory-core/src/test/java/com/davidparry/factory/testsupport/PassReplies.java), [TechnicalDesignStepTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/TechnicalDesignStepTest.java), [ci.sh](../files/build/ci-sh.md), [pom.xml](../../../pom.xml) and [run.sh](../files/local/run-sh.md).
- [`src/test/resources/archunit.properties`](../../../factory-core/src/test/resources/archunit.properties): The domain package is deliberately thin until phase 2, so the domain rules match no classes yet.
- [`src/test/resources/golden/broken/unknown-status.json`](../../../factory-core/src/test/resources/golden/broken/unknown-status.json): Read by [GoldenSetTest](../../../factory-core/src/test/java/com/davidparry/factory/golden/GoldenSetTest.java).
- [`src/test/resources/golden/design/cites-ac.json`](../../../factory-core/src/test/resources/golden/design/cites-ac.json): Read by [DesignGoldenTest](../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignGoldenTest.java).
- [`src/test/resources/golden/design/unknown-id.json`](../../../factory-core/src/test/resources/golden/design/unknown-id.json): Read by [DesignGoldenTest](../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignGoldenTest.java).
- [`src/test/resources/golden/readiness/needs-clarification.json`](../../../factory-core/src/test/resources/golden/readiness/needs-clarification.json): Read by [GoldenCases](../../../factory-core/src/test/java/com/davidparry/factory/golden/GoldenCases.java).
- [`src/test/resources/golden/readiness/ready-cited.json`](../../../factory-core/src/test/resources/golden/readiness/ready-cited.json): Read by [GoldenCases](../../../factory-core/src/test/java/com/davidparry/factory/golden/GoldenCases.java).
- [`src/test/resources/scripted-factory.properties`](../../../factory-core/src/test/resources/scripted-factory.properties): The factory core on scripted models, for ScriptedFactory. Read by [ScriptedFactoryTest](../../../factory-core/src/test/java/com/davidparry/scripted/ScriptedFactoryTest.java).
- Agent packs: [design-components](../agents/design-components.md), [design.risks](../agents/design.risks.md), [design.task-plan](../agents/design.task-plan.md), [design.technical](../agents/design.technical.md), [improvement.draft](../agents/improvement.draft.md), [improvement.review](../agents/improvement.review.md), [improvement.triage](../agents/improvement.triage.md), [readiness](../agents/readiness.md) and [traceability](../agents/traceability.md).

Test sources: 165 files under `src/test/java` and 0 under `src/integration/java`.

Plugins:

- `maven-surefire-plugin`: DomainModulesTest writes or checks docs/domain-modules.md, as factory-app does the chapters.
- `maven-jar-plugin`: The scripted models, fixtures and golden cases, for the app's context tests and E2E.

## Training

1. What does the `factory-core` module hold?
2. Which project modules does `factory-core` use?
3. How does `factory-core` register its classes?

### Answers

1. Domain, ports, in-memory adapters and the Embabel agents every run executes on.
2. None. It uses libraries only.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `CoreModule`; `META-INF/services/jakarta.validation.ConstraintValidator` names `DesignChecks.Cites`, `DesignChecks.Traces`, `DesignChecks.Covers`, `DesignChecks.Fits`; `META-INF/spring.factories` names `BackendAutoConfigurationFilter`; `META-INF/spring.factories` names `BackendNotPackagedFailureAnalyzer`.
