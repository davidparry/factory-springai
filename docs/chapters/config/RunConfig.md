# RunConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java).

## The type

Runs, as Embabel agent processes: the packs each step reads, the steps the `factory-pass` agent's stages call, the run's budget and limits, the tools a step may call, and the `Runs` that start, answer and resume a run by its work id, which is its process id.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties({ RunProperties.class, GovernanceProperties.class, ContextProperties.class })`.

Beans:

- `AgentPacks agentPacks(ResourceLoader resources)`: Every pack under `classpath:agents/`; a pack without its template fails startup.
- `HumanRulebook humanRulebook(AgentPacks packs)`
- `KillSwitch killSwitch(GovernanceProperties governance)`: This process's kill switch, engaged at startup when `factory.governance.kill-switch` is set.
- `PassLimits passLimits(KillSwitch killSwitch, Clock clock, RunProperties properties)`
- `Budget runBudget(RunProperties properties)`: The tokens, actions and dollars one run may spend before Embabel stops it.
- `RunLocks runLocks()`
- `RunStates runStates(Clock clock)`
- `AgentProcessIdGenerator workIdProcessIds()`: A run's process id is its work id, so a work has one run, and its id finds it.
- `HumanLinks humanLinks(ContextRepository contexts)`
- `HumanRequests humanRequests(HumanRulebook rules, RequestTokens tokens, HumanLinks links, Clock clock, ObjectProvider<PassListener> listeners)`
- `BoardTools boardTools(AgentPlatform platform, JsonMapper json)`
- `StepTools stepTools(BoardTools board, ObjectProvider<SyncMcpToolCallbackProvider> mcp, AgentPacks packs, ContextProperties context, ObjectProvider<PassListener> listeners, ObjectProvider<ToolTrace> traces)`: The tools a pack may list, and every MCP tool the client discovered, each refused unless its call carries the running agent.
- `PassSteps passSteps(AgentPacks packs, InputScreen screen, RunProperties properties, PassLimits limits, HumanRequests requests, StepModels models, ObjectProvider<StepMemory> memory, StepTools tools, JsonMapper json, Clock clock, ObjectProvider<PassListener> listeners)`
- `EmbabelRuns runs(AgentPlatform platform, AgentProcessRepository processes, ContextRepository contexts, PassLimits limits, Budget budget, RunStates states, RunLocks locks, Clock clock)`
- `ScreenOverride screenOverride(AgentPlatform platform, InputScreen screen, DecisionServiceRegistry registry, EmbabelRuns runs)`: Lets a reviewer overrule the screen on one work, asking the screen's decision service outside a run.
- `ContextPromotion contextPromotion(ContextRepository contexts)`
- `PassEvents passEvents(RunStates states, HumanDesk desk, RunNotice notice, RunArchive archive, ContextPromotion promotion, ObjectProvider<RunLearning> learning, JsonMapper json)`: What a run's waits and ends tell people, the archive, its contexts and long-term memory.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `SyncMcpToolCallbackProvider`.** Exposes a configured MCP client's tools as ToolCallbacks. RunConfig wraps each as an Embabel tool that sends only the allowed metadata and reports the call. RunConfig uses `SyncMcpToolCallbackProvider` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RunConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RunConfig uses `EnableConfigurationProperties` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. RunConfig uses `JsonMapper` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. RunConfig uses `Tool` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. RunConfig uses `DecisionServiceRegistry` in this file.

## Training

1. What is `RunConfig` responsible for?
2. Which beans does `RunConfig` define?
3. What does the `passSteps` bean of `RunConfig` take?

### Answers

1. Runs, as Embabel agent processes: the packs each step reads, the steps the `factory-pass` agent's stages call, the run's budget and limits, the tools a step may call, and the `Runs` that start, answer and resume a run by its work id, which is its process id.
2. `agentPacks`, `humanRulebook`, `killSwitch`, `passLimits`, `runBudget`, `runLocks`, `runStates`, `workIdProcessIds`, `humanLinks`, `humanRequests`, `boardTools`, `stepTools`, `passSteps`, `runs`, `screenOverride`, `contextPromotion`, `passEvents`.
3. `passSteps` takes `packs` (`AgentPacks`), `screen` (`InputScreen`), `properties` (`RunProperties`), `limits` (`PassLimits`), `requests` (`HumanRequests`), `models` (`StepModels`), `memory` (`ObjectProvider<StepMemory>`), `tools` (`StepTools`), `json` (`JsonMapper`), `clock` (`Clock`) and `listeners` (`ObjectProvider<PassListener>`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java).
