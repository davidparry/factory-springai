# LongTermConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/LongTermConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/LongTermConfig.java).

## The type

Long-term memory, as DICE keeps it in the `long-term` backend. A completed run's answers and readiness verdict become propositions in each context it ran on, revised by DICE on the model role against what the context holds, and consolidated by DICE's dream loop: abstraction, contradiction resolution and the decay sweep. A step whose pack has a `long-term` block reads them back through a DICE `Memory`. Propositions are embedded with Embabel's default embedding model, ONNX all-MiniLM-L6-v2 in this process unless one is configured.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(LongTermProperties.class)`.

Beans:

- `LongTermEmbeddings longTermEmbeddings(ModelProvider models)`
- `PropositionRepository inMemoryPropositions(LongTermEmbeddings embeddings)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "memory")`: Propositions in this process, when `factory.memory.long-term.backend` is `memory`.
- `StepMemory longTermStepMemory(PropositionRepository propositions, LongTermProperties properties)`
- `RunLearning longTermLearning(PropositionRepository propositions, ObjectProvider<Ai> ais, LongTermProperties properties, Clock clock)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. LongTermConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. LongTermConfig uses `EnableConfigurationProperties` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. LongTermConfig uses `Ai` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. LongTermConfig uses `LlmOptions` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. LongTermConfig uses `LlmPropositionAbstractor` in this file.

## Training

1. What is `LongTermConfig` responsible for?
2. Which beans does `LongTermConfig` define?
3. What does the `longTermLearning` bean of `LongTermConfig` take?

### Answers

1. Long-term memory, as DICE keeps it in the `long-term` backend.
2. `longTermEmbeddings`, `inMemoryPropositions`, `longTermStepMemory`, `longTermLearning`.
3. `longTermLearning` takes `propositions` (`PropositionRepository`), `ais` (`ObjectProvider<Ai>`), `properties` (`LongTermProperties`) and `clock` (`Clock`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/LongTermConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/LongTermConfig.java).
