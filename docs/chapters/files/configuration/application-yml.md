# application.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application.yml](../../../../factory-app/src/main/resources/application.yml).

## The file

The factory's defaults, which every profile starts from: the providers' keys and endpoints, how Embabel runs each pass, the backend each component uses, the models each agent category runs on with their prices and budgets, the input screen, tool limits, memory, run limits, and what actuator exposes. A profile's file beside this one, application-\<profile>.yml, overrides keys for one configuration, and spring.profiles.default makes local the profile when none is set.

Settings:

- `spring`
- `spring.application`
- `spring.profiles`
- `spring.http`
- `spring.ai`
- `spring.ai.openai`: Only the keys and endpoints are read here.
- `embabel`: Embabel runs each pass as one agent process, factory-pass, planned by GOAP over its stages.
- `embabel.models`
- `embabel.models.default-llm` = `${factory.models.design.model}`: Embabel's default model, which no step uses: each step's model comes from its role through the factory's RoleResolver.
- `embabel.models.default-embedding-model` = `all-MiniLM-L6-v2`: logs that the default embedding service is not registered, and propositions are found by their words.
- `embabel.agent`
- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.cloud` = `local`: The backend each component uses.
- `factory.spend`
- `factory.messages`
- `factory.archive`
- `factory.secrets`
- `factory.improvement`: The replay of every finished pass. Bound to [ImprovementProperties](../../config/ImprovementProperties.md).
- `factory.admin`: Required when the local profile is not active.
- `factory.governance`: The person accountable for this deployment, and the kill switch. Bound to [GovernanceProperties](../../config/GovernanceProperties.md).
- `factory.hitl`: The technical design step asks a person. Bound to [HitlProperties](../../config/HitlProperties.md).
- `factory.aws`: bound to [AwsProperties](../../adapter/aws/AwsProperties.md).
- `factory.aws.endpoint` = `""`: Empty: the region's own endpoints.
- `factory.aws.access-key` = `""`: Empty: the SDK's default credential chain (environment, profile, web identity, container or instance role).
- `factory.gcp`: bound to [GcpProperties](../../adapter/gcp/GcpProperties.md).
- `factory.gcp.endpoint` = `""`: Empty: Google's own APIs with Application Default Credentials.
- `factory.gcp.project` = `""`: Required once a component uses gcp or firestore.
- `factory.models`: bound to [ModelsProperties](../../config/ModelsProperties.md).
- `factory.models.design`: Each category is the default for its agents.
- `factory.models.decision`: The judge.
- `factory.models.prices`: US dollars per million input and output tokens.
- `factory.models.cooldown` = `60s`: How long a model that failed a call (down, rate-limited, refusing the key, missing) is left alone.
- `factory.models.token-budgets`: Tokens one model may spend in this process per rolling minute, day and month (per-minute, per-day, per-month; a month is 30 days), prompt and completion together.
- `factory.models.cost-budgets`: US dollars one model may spend in this process per rolling minute, day and month, at the prices above, counted the same way.
- `factory.screen`: attack, deceive, spy on or hurt people or systems as harmful-request, and anything else the scope does not cover as out-of-scope. Bound to [ModelJarsScreenProperties](../../adapter/modeljars/ModelJarsScreenProperties.md).
- `factory.screen.model`: For modeljars: a marker on the classpath, named by its full coordinate, and the JVM flags the judge needs.
- `factory.screen.num-ctx` = `8192`: Sizes its KV cache: the screen sends at most 6,000 characters at a time, with its questions.
- `factory.context`: The tools a step's model sees. Bound to [ContextProperties](../../config/ContextProperties.md).
- `factory.context.tool-result-max-tokens` = `1000`: A tool result is cut to this many tokens before the model sees it.
- `factory.context.max-calls-per-tool` = `5`: Calls one step may make to each of its tools; the next fails the step as tool-limit.
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.memory.backend` = `memory`: Process-local adapters for process snapshots, contexts and long-term memory, unless one sets factory.memory.\<part>.backend (board, context or long-term).
- `factory.memory.long-term`: DICE propositions a completed run leaves in each of its contexts, revised on the decision role against what the context already holds. Bound to [LongTermProperties](../../config/LongTermProperties.md).
- `factory.runs`: bound to [RunProperties](../../config/RunProperties.md).
- `factory.runs.token` = `""`: Bearer token for /api/runs.
- `factory.runs.max-actions` = `40`: Actions one pass may run, Embabel's Budget.actions: every readiness round, design step, human request and retry.
- `factory.runs.max-tokens` = `600000`: Prompt and completion tokens over every model call of a pass, Embabel's Budget.tokens.
- `factory.runs.max-cost` = `20.0`: US dollars one pass may spend at factory.models.prices, Embabel's Budget.cost.
- `factory.runs.max-duration` = `30m`: Wall time from a run's first start, waiting for answers included.
- `factory.runs.max-clarification-rounds` = `3`: Readiness rounds before a run that still needs answers is escalated.
- `factory.runs.retry`: Each step's tries, Embabel's ActionQos: a failed try waits backoff-millis, then backoff-multiplier times longer each time, at most backoff-max-interval.
- `factory.prometheus`
- `factory.prometheus.url` = `${FACTORY_PROMETHEUS_URL:}`: The Prometheus tab reads stored samples and alerts from this server.
- `management`
- `management.endpoints`
- `management.endpoint`
- `management.prometheus`
- `logging`
- `logging.level`
- `logging.level.org.springframework.ai` = `INFO`: Prompt and completion content logging stays off; it would put requirement text into logs.

## Training

1. What is `application.yml` for?
2. Which settings does `application.yml` set?
3. Which classes bind the settings under `factory`?

### Answers

1. The factory's defaults, which every profile starts from: the providers' keys and endpoints, how Embabel runs each pass, the backend each component uses, the models each agent category runs on with their prices and budgets, the input screen, tool limits, memory, run limits, and what actuator exposes.
2. `spring.application`, `spring.profiles`, `spring.http`, `spring.ai`, `embabel.models`, `embabel.agent`, `factory.cloud`, `factory.spend`, `factory.messages`, `factory.archive`, `factory.secrets`, `factory.improvement`, `factory.admin`, `factory.governance`, `factory.hitl`, `factory.aws` and 11 more.
3. [CloudProperties](../../config/CloudProperties.md) binds `factory`, [AwsProperties](../../adapter/aws/AwsProperties.md) binds `factory.aws`, [ContextProperties](../../config/ContextProperties.md) binds `factory.context`, [CosmosMemoryProperties](../../adapter/azure/CosmosMemoryProperties.md) binds `factory.cosmos`, [DynamoMemoryProperties](../../adapter/aws/DynamoMemoryProperties.md) binds `factory.dynamodb`, [GcpProperties](../../adapter/gcp/GcpProperties.md) binds `factory.gcp`, [GovernanceProperties](../../config/GovernanceProperties.md) binds `factory.governance`, [HitlProperties](../../config/HitlProperties.md) binds `factory.hitl`, [ImprovementProperties](../../config/ImprovementProperties.md) binds `factory.improvement`, [KafkaBackendProperties](../../adapter/kafka/KafkaBackendProperties.md) binds `factory.kafka`, [MemoryProperties](../../config/MemoryProperties.md) binds `factory.memory`, [LongTermProperties](../../config/LongTermProperties.md) binds `factory.memory.long-term`, [ModelJarsProperties](../../adapter/modeljars/ModelJarsProperties.md) binds `factory.modeljars`, [ModelsProperties](../../config/ModelsProperties.md) binds `factory.models`, [ObsidianBackendProperties](../../adapter/obsidian/ObsidianBackendProperties.md) binds `factory.obsidian`, [RedisBackendProperties](../../adapter/redis/RedisBackendProperties.md) binds `factory.redis`, [RunProperties](../../config/RunProperties.md) binds `factory.runs` and [ModelJarsScreenProperties](../../adapter/modeljars/ModelJarsScreenProperties.md) binds `factory.screen`.
