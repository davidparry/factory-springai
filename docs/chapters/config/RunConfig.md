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
- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `RunConfig`: `Tool` in `stepTools`.
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `RunConfig`: `AgentPlatform` in `boardTools`, `runs` and `screenOverride`.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `RunConfig`: `AgentProcessRepository` in `runs`.
- **Embabel budgets and early termination.** What stops a process between actions. A Budget caps its actions, tokens and cost, 40, 600,000 and 20 US dollars for a run, as early-termination policies, and EarlyTerminationPolicy.firstOf adds PassLimits' two: the kill switch, and the run's deadline less the time it waited for people's decisions. A process one of them stops is TERMINATED with the EarlyTermination it gave, which RunStates turns into the run's reason; Usage is what the process spent. In `RunConfig`: `Budget` in `runBudget` and `runs`.
- **Embabel process ids.** Names each new process. WorkIdProcessIds makes a run's process id the work id its tool-call context carries, so the platform, the snapshot store and the API all find REQ-1 under REQ-1; a process started without one gets a random id, as Embabel's own does. In `RunConfig`: `AgentProcessIdGenerator` in `workIdProcessIds`.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `RunConfig`: `ContextRepository` in `humanLinks`, `runs` and `contextPromotion`.
- **Embabel MCP tools.** How an MCP server's tools become Embabel tools, and what of a call's tool-call context reaches the server. SpringToolCallbackWrapper turns each tool of Spring AI's MCP client into an Embabel Tool, GuardedMcpTool refuses a call made outside a step, and FactoryMcpMeta, a ToolCallContextMcpMetaConverter, sends only the agent and the call's id as the call's _meta. In `RunConfig`: `SpringToolCallbackWrapper` in `stepTools`.
- **Embabel decisions.** Multiple-choice questions about a text, asked of the DecisionService the registry holds for a role. ScreenQuestions is the input screen's DecisionSpec of three ChoiceQuestionSpecs, and InputScreen asks it of the screen role's service and reads each answer's probabilities. PhraseDecisions and ModelJarsDecisions are the factory's own services, which answer a whole set as one QuestionSetExecution. In `RunConfig`: `DecisionServiceRegistry` in `screenOverride`.

## Training

1. What is `RunConfig` responsible for?
2. Which beans does `RunConfig` define?
3. What does the `passSteps` bean of `RunConfig` take?
4. Which Embabel pieces does `RunConfig` use, and where?

### Answers

1. Runs, as Embabel agent processes: the packs each step reads, the steps the `factory-pass` agent's stages call, the run's budget and limits, the tools a step may call, and the `Runs` that start, answer and resume a run by its work id, which is its process id.
2. `agentPacks`, `humanRulebook`, `killSwitch`, `passLimits`, `runBudget`, `runLocks`, `runStates`, `workIdProcessIds`, `humanLinks`, `humanRequests`, `boardTools`, `stepTools`, `passSteps`, `runs`, `screenOverride`, `contextPromotion`, `passEvents`.
3. `passSteps` takes `packs` (`AgentPacks`), `screen` (`InputScreen`), `properties` (`RunProperties`), `limits` (`PassLimits`), `requests` (`HumanRequests`), `models` (`StepModels`), `memory` (`ObjectProvider<StepMemory>`), `tools` (`StepTools`), `json` (`JsonMapper`), `clock` (`Clock`) and `listeners` (`ObjectProvider<PassListener>`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java).
4. Embabel tools: `Tool` in `stepTools`. Embabel platform and processes: `AgentPlatform` in `boardTools`, `runs` and `screenOverride`. Embabel process repository: `AgentProcessRepository` in `runs`. Embabel budgets and early termination: `Budget` in `runBudget` and `runs`. Embabel process ids: `AgentProcessIdGenerator` in `workIdProcessIds`. Embabel contexts: `ContextRepository` in `humanLinks`, `runs` and `contextPromotion`. Embabel MCP tools: `SpringToolCallbackWrapper` in `stepTools`. Embabel decisions: `DecisionServiceRegistry` in `screenOverride`.
