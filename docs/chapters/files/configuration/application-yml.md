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
- `spring.ai.retry`: spring.ai.model.chat is deliberately unset.
- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.cloud` = `local`: The backend each component uses.
- `factory.spend`
- `factory.messages`
- `factory.archive`
- `factory.sandbox`: Checkouts for a session live here, one directory per repository: \<root>/\<session id>/\<name>.
- `factory.catalog`: A checkout's requirements/ file that holds this many requirements, asks and derived ones together, takes no new ask.
- `factory.spec`: The spec MCP server, factory-spec-mcp: one per checkout, started on the java the factory runs on when a step first asks for that checkout's tools, and stopped once it has been idle this long, to start again on the next call. Bound to [SpecProperties](../../config/SpecProperties.md).
- `factory.cli`: One command server per session, rooted at \<sandbox>/\<server session id>.
- `factory.hitl`: The catalog step asks a person when this directory cannot be created. Bound to [HitlProperties](../../config/HitlProperties.md).
- `factory.requirements`: A READY verdict is written here, as target/requirements/requirements.json, and into long-term memory.
- `factory.secrets`
- `factory.improvement`: The replay of every finished pass. Bound to [ImprovementProperties](../../config/ImprovementProperties.md).
- `factory.canary`: The readiness canary replays the golden cases, and a renumbered copy of each, on a board of its own. Bound to [CanaryProperties](../../config/CanaryProperties.md).
- `factory.admin`: Required when the local profile is not active, unless people is set.
- `factory.governance`: The person accountable for this deployment, and the kill switch. Bound to [GovernanceProperties](../../config/GovernanceProperties.md).
- `factory.aws`: bound to [AwsProperties](../../adapter/aws/AwsProperties.md).
- `factory.aws.endpoint` = `""`: Empty: the region's own endpoints.
- `factory.aws.access-key` = `""`: Empty: the SDK's default credential chain (environment, profile, web identity, container or instance role).
- `factory.gcp`: bound to [GcpProperties](../../adapter/gcp/GcpProperties.md).
- `factory.gcp.endpoint` = `""`: Empty: Google's own APIs with Application Default Credentials.
- `factory.gcp.project` = `""`: Required once a component uses gcp or firestore.
- `factory.models`: bound to [ModelsProperties](../../config/ModelsProperties.md).
- `factory.models.allowed`: Guardrail: an agent may only run on a model named here, fallbacks included.
- `factory.models.design`: Each category is the default for its agents.
- `factory.models.decision`: The judge.
- `factory.models.token-budgets`: Tokens one model may spend in this process per rolling minute, day and month (per-minute, per-day, per-month; a month is 30 days), prompt and completion together, with the prompt tokens read from or written to a cache counted like any other.
- `factory.models.cost-budgets`: US dollars one model may spend in this process per rolling minute, day and month, at the prices in models/profiles.yml.
- `factory.models.verify-limits` = `true`: Each model's profile is compared with what its provider reports (Anthropic's Models API, Ollama's /api/show) on the model's first call and from /actuator/health, never at startup.
- `factory.models.verify-limits-recheck` = `1m`: How soon a provider that could not be asked, or that had no such model, is asked again.
- `factory.screen`: Text sent to the factory, the requirements and every answer a person gives, is screened on each pass before any agent reads it, and a refusal escalates the run for a person to review. Bound to [ModelJarsScreenProperties](../../adapter/modeljars/ModelJarsScreenProperties.md).
- `factory.screen.model`: For modeljars: needs a profile pinning its weights, a place on factory.models.allowed and the JVM flags the judge needs.
- `factory.screen.num-ctx` = `8192`: Sizes its KV cache: the screen sends at most 6,000 characters at a time, with its questions.
- `factory.context`: What every agent's context budget sets aside besides its prompt and reply. Bound to [ContextProperties](../../config/ContextProperties.md).
- `factory.context.tool-result-max-tokens` = `1000`: A tool result is cut to this many tokens before the model sees it.
- `factory.context.reserved-tool-calls` = `2`: Tool results an agent with tools reserves room for in each call.
- `factory.context.safety-margin-tokens` = `256`: Slack for estimate error and the provider's chat template.
- `factory.context.truncation-ratio` = `0.5`: Ollama drops the start of an overflowing prompt without an error; a call that reports fewer prompt tokens than this share of the estimate fails as context-truncated.
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.memory.backend` = `memory`: Process-local adapters for the board, context, long-term and locks, unless one sets factory.memory.\<part>.backend.
- `factory.memory.long-term`: Propositions a completed run leaves in each of its contexts.
- `factory.memory.scope`: Whose memory this instance keeps.
- `factory.memory.episodes`: Where episodes are kept: memory keeps them in this process, and jdbc, redis, mongodb, dynamodb, cosmos or obsidian in that store; Flyway creates the jdbc table.
- `factory.a2a`
- `factory.a2a.enabled` = `false`: Serves the factory as an A2A agent: JSON-RPC at /a2a, behind factory.runs.token, and the agent card at /.well-known/agent-card.json.
- `factory.a2a.url` = `""`: The address the card gives for /a2a.
- `factory.a2a.wait` = `10m`: How long a message waits for the pass it starts.
- `factory.intake`
- `factory.intake.enabled` = `false`: Takes work as events, behind factory.runs.token: POST /api/intake/events, a CloudEvents 1.0 event in structured JSON, and POST /api/intake/alertmanager, an Alertmanager v4 webhook, whose firing alerts each start a run owned by factory.governance.owner.
- `factory.runs`: bound to [RunProperties](../../config/RunProperties.md).
- `factory.runs.token` = `""`: Bearer token for /api/runs, /api/intake and /a2a.
- `factory.runs.max-steps` = `16`: Distinct steps one run may start; readiness rounds and design count separately.
- `factory.runs.max-tokens` = `600000`: Prompt and completion tokens over every attempt of every step, including the pessimistic estimate on the call in progress.
- `factory.runs.max-duration` = `30m`: Wall time from a run's first start, waiting for answers included.
- `factory.runs.max-clarification-rounds` = `3`: Readiness rounds before a run that still needs answers is escalated.
- `factory.runs.max-questions` = `5`: Questions the notice of a run waiting for answers asks in one round: the verdict's missing items that no earlier round asked, in the verdict's order.
- `factory.runs.step-deadline` = `5m`: Nothing retries past this, counted from when the step starts or resumes.
- `factory.runs.transient-retries` = `2`: Provider or network failures; each retry waits initial-backoff \* multiplier^(n-1), at most max-backoff.
- `factory.runs.conflict-retries` = `2`: Another writer moved the board; reruns start at once.
- `factory.runs.semantic-retries` = `1`: Unusable answers; the retry tells the model what went wrong.
- `factory.runs.max-consecutive-failures` = `3`: Failures in a row, of any class, that escalate a step.
- `factory.runs.promote-slices` = `[prior-qa]`: Slices copied into the run's memory contexts when it completes.
- `factory.runs.lease` = `30s`: One pass of a work runs at a time, on any instance; another pass of the work waits for it.
- `factory.prometheus`
- `factory.prometheus.url` = `${FACTORY_PROMETHEUS_URL:}`: The Prometheus tab reads stored samples and alerts from this server.
- `management`
- `management.endpoints`
- `management.endpoint`
- `management.prometheus`
- `logging`
- `logging.level`
- `logging.level.org.springframework.ai` = `INFO`: Prompt and completion content logging stays off; it would put requirement text into logs.
- `logging.level.org.springframework.ai.chat.client.advisor.StructuredOutputValidationAdvisor` = `ERROR`: Its WARN line quotes the JSON parser's message, which can carry fragments of the model's output.

## Training

1. What is `application.yml` for?
2. Which settings does `application.yml` set?
3. Which classes bind the settings under `factory`?

### Answers

1. The factory's defaults, which every profile starts from: Spring AI's providers and their retries, the backend each component uses, the models each agent category runs on with their budgets and routing, the input screen, context budgets, memory, run limits, and what actuator exposes.
2. `spring.application`, `spring.profiles`, `spring.http`, `spring.ai`, `factory.cloud`, `factory.spend`, `factory.messages`, `factory.archive`, `factory.sandbox`, `factory.catalog`, `factory.spec`, `factory.cli`, `factory.hitl`, `factory.requirements`, `factory.secrets`, `factory.improvement` and 17 more.
3. [CloudProperties](../../config/CloudProperties.md) binds `factory`, [AwsProperties](../../adapter/aws/AwsProperties.md) binds `factory.aws`, [CanaryProperties](../../config/CanaryProperties.md) binds `factory.canary`, [ContextProperties](../../config/ContextProperties.md) binds `factory.context`, [CosmosMemoryProperties](../../adapter/azure/CosmosMemoryProperties.md) binds `factory.cosmos`, [DynamoMemoryProperties](../../adapter/aws/DynamoMemoryProperties.md) binds `factory.dynamodb`, [GcpProperties](../../adapter/gcp/GcpProperties.md) binds `factory.gcp`, [GovernanceProperties](../../config/GovernanceProperties.md) binds `factory.governance`, [HitlProperties](../../config/HitlProperties.md) binds `factory.hitl`, [ImprovementProperties](../../config/ImprovementProperties.md) binds `factory.improvement`, [KafkaBackendProperties](../../adapter/kafka/KafkaBackendProperties.md) binds `factory.kafka`, [MemoryProperties](../../config/MemoryProperties.md) binds `factory.memory`, [ComposeProperties](../../config/ComposeProperties.md) binds `factory.memory.v2.compose`, [ModelJarsProperties](../../adapter/modeljars/ModelJarsProperties.md) binds `factory.modeljars`, [ModelsProperties](../../config/ModelsProperties.md) binds `factory.models`, [MongoBackendProperties](../../adapter/mongodb/MongoBackendProperties.md) binds `factory.mongodb`, [ObsidianBackendProperties](../../adapter/obsidian/ObsidianBackendProperties.md) binds `factory.obsidian`, [RedisBackendProperties](../../adapter/redis/RedisBackendProperties.md) binds `factory.redis`, [RunProperties](../../config/RunProperties.md) binds `factory.runs`, [ModelJarsScreenProperties](../../adapter/modeljars/ModelJarsScreenProperties.md) binds `factory.screen` and [SpecProperties](../../config/SpecProperties.md) binds `factory.spec`.
