# application.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application.yml](../../../../factory-app/src/main/resources/application.yml).

## The file

The factory's defaults, which every profile starts from: Spring AI's providers and their retries, the backend each component uses, the models each agent category runs on with their budgets and routing, the input screen, context budgets, memory, run limits, and what actuator exposes. A profile's file beside this one, application-\<profile>.yml, overrides keys for one configuration, and spring.profiles.default makes local the profile when none is set.

Settings:

- `spring`
- `spring.application`
- `spring.profiles`
- `spring.http`
- `spring.ai`
- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.assurance`: Judging and the security checkpoints.
- `factory.cloud` = `local`: The backend each component uses.
- `factory.spend`
- `factory.messages`
- `factory.archive`
- `factory.sandbox`: Checkouts for a session live here, one directory per repository: \<root>/\<session id>/\<name>.
- `factory.applications`: Local directories a run may name. Bound to [ApplicationsProperties](../../config/ApplicationsProperties.md).
- `factory.catalog`: A checkout's requirements/ file that holds this many requirements, asks and derived ones together, takes no new ask.
- `factory.spec`: The spec MCP server, factory-spec-mcp: one per checkout, started on the java the factory runs on when a step first asks for that checkout's tools, and stopped once it has been idle this long, to start again on the next call. Bound to [SpecProperties](../../config/SpecProperties.md).
- `factory.tests`: container unless sandbox is host, with only the variables a build tool needs, and stopped with every process it started after the timeout, which has to end inside runs.step-deadline.
- `factory.hitl`: The catalog step asks a person when this directory cannot be created. Bound to [HitlProperties](../../config/HitlProperties.md).
- `factory.requirements`: A READY verdict is written here, as target/requirements/requirements.json, and into long-term memory.
- `factory.improvement`: The replay of every finished pass. Bound to [ImprovementProperties](../../config/ImprovementProperties.md).
- `factory.canary`: The readiness canary replays the golden cases, and a renumbered copy of each, on a board of its own. Bound to [CanaryProperties](../../config/CanaryProperties.md).
- `factory.admin`: Required when the local profile is not active, unless people is set.
- `factory.governance`: The person accountable for this deployment, and the kill switch. Bound to [GovernanceProperties](../../config/GovernanceProperties.md).
- `factory.aws`: bound to [AwsProperties](../../adapter/aws/AwsProperties.md).
- `factory.gcp`: bound to [GcpProperties](../../adapter/gcp/GcpProperties.md).
- `factory.models`: bound to [ModelsProperties](../../config/ModelsProperties.md).
- `factory.screen`: Text sent to the factory, the requirements and every answer a person gives, is screened on each pass before any agent reads it, and a refusal escalates the run for a person to review. Bound to [ModelJarsScreenProperties](../../adapter/modeljars/ModelJarsScreenProperties.md).
- `factory.context`: What every agent's context budget sets aside besides its prompt and reply. Bound to [ContextProperties](../../config/ContextProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.a2a`
- `factory.intake`
- `factory.runs`: bound to [RunProperties](../../config/RunProperties.md).
- `factory.metrics`
- `factory.prometheus`
- `management`
- `management.endpoints`
- `management.endpoint`
- `management.prometheus`
- `logging`
- `logging.level`

## Training

1. What is `application.yml` for?
2. Which settings does `application.yml` set?
3. Which classes bind the settings under `factory`?

### Answers

1. The factory's defaults, which every profile starts from: Spring AI's providers and their retries, the backend each component uses, the models each agent category runs on with their budgets and routing, the input screen, context budgets, memory, run limits, and what actuator exposes.
2. `spring.application`, `spring.profiles`, `spring.http`, `spring.ai`, `factory.assurance`, `factory.cloud`, `factory.spend`, `factory.messages`, `factory.archive`, `factory.sandbox`, `factory.applications`, `factory.catalog`, `factory.spec`, `factory.tests`, `factory.hitl`, `factory.requirements` and 19 more.
3. [CloudProperties](../../config/CloudProperties.md) binds `factory`, [ApplicationsProperties](../../config/ApplicationsProperties.md) binds `factory.applications`, [SecurityReviewProperties](../../config/SecurityReviewProperties.md) binds `factory.assurance.security-review`, [AwsProperties](../../adapter/aws/AwsProperties.md) binds `factory.aws`, [CanaryProperties](../../config/CanaryProperties.md) binds `factory.canary`, [ContextProperties](../../config/ContextProperties.md) binds `factory.context`, [CosmosMemoryProperties](../../adapter/azure/CosmosMemoryProperties.md) binds `factory.cosmos`, [DynamoMemoryProperties](../../adapter/aws/DynamoMemoryProperties.md) binds `factory.dynamodb`, [GcpProperties](../../adapter/gcp/GcpProperties.md) binds `factory.gcp`, [GovernanceProperties](../../config/GovernanceProperties.md) binds `factory.governance`, [HitlProperties](../../config/HitlProperties.md) binds `factory.hitl`, [ImprovementProperties](../../config/ImprovementProperties.md) binds `factory.improvement`, [KafkaBackendProperties](../../adapter/kafka/KafkaBackendProperties.md) binds `factory.kafka`, [MemoryProperties](../../config/MemoryProperties.md) binds `factory.memory`, [ComposeProperties](../../config/ComposeProperties.md) binds `factory.memory.v2.compose`, [ModelJarsProperties](../../adapter/modeljars/ModelJarsProperties.md) binds `factory.modeljars`, [ModelsProperties](../../config/ModelsProperties.md) binds `factory.models`, [MongoBackendProperties](../../adapter/mongodb/MongoBackendProperties.md) binds `factory.mongodb`, [ObsidianBackendProperties](../../adapter/obsidian/ObsidianBackendProperties.md) binds `factory.obsidian`, [RedisBackendProperties](../../adapter/redis/RedisBackendProperties.md) binds `factory.redis`, [RunProperties](../../config/RunProperties.md) binds `factory.runs`, [ModelJarsScreenProperties](../../adapter/modeljars/ModelJarsScreenProperties.md) binds `factory.screen`, [SpecProperties](../../config/SpecProperties.md) binds `factory.spec` and [TestRunProperties](../../config/TestRunProperties.md) binds `factory.tests.run`.
