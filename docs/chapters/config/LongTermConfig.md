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
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `LongTermConfig`: `Ai` and `LlmOptions` in `longTermLearning`.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `LongTermConfig`: `ModelProvider` in `longTermEmbeddings`.
- **DICE dream loop.** Consolidates a context's long-term memory once enough has changed there. Its passes abstract many propositions into fewer summaries, resolve contradictions and mark faded propositions stale; DreamLoop runs DICE's orchestrator over each context a completed run learned in. In `LongTermConfig`: `LlmPropositionAbstractor`, `AbstractionPass`, `ContradictionResolutionPass`, `DecaySweepPass`, `CollectorRunner`, `DecayCollectorStrategy` and `DefaultDreamLoopOrchestrator` in `longTermLearning`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `LongTermConfig`: `PropositionRepository` in `inMemoryPropositions`, `longTermStepMemory` and `longTermLearning`; `InMemoryPropositionRepository` in `inMemoryPropositions`.
- **DICE revision.** Weighs each new proposition against what its context already holds. LongTermLearning asks DICE's LlmPropositionReviser, on the dice-revision role, and saves what each RevisionResult leaves: a new proposition, a merge, a reinforcement, a generalization, or a contradiction that lowers the original's confidence. When revision fails, the propositions are saved as they were offered. In `LongTermConfig`: `LlmPropositionReviser` in `longTermLearning`.

## Training

1. What is `LongTermConfig` responsible for?
2. Which beans does `LongTermConfig` define?
3. What does the `longTermLearning` bean of `LongTermConfig` take?
4. Which Embabel pieces does `LongTermConfig` use, and where?

### Answers

1. Long-term memory, as DICE keeps it in the `long-term` backend.
2. `longTermEmbeddings`, `inMemoryPropositions`, `longTermStepMemory`, `longTermLearning`.
3. `longTermLearning` takes `propositions` (`PropositionRepository`), `ais` (`ObjectProvider<Ai>`), `properties` (`LongTermProperties`) and `clock` (`Clock`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/LongTermConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/LongTermConfig.java).
4. Embabel prompt runner: `Ai` and `LlmOptions` in `longTermLearning`. Embabel embeddings: `ModelProvider` in `longTermEmbeddings`. DICE dream loop: `LlmPropositionAbstractor`, `AbstractionPass`, `ContradictionResolutionPass`, `DecaySweepPass`, `CollectorRunner`, `DecayCollectorStrategy` and `DefaultDreamLoopOrchestrator` in `longTermLearning`. DICE proposition repository: `PropositionRepository` in `inMemoryPropositions`, `longTermStepMemory` and `longTermLearning`; `InMemoryPropositionRepository` in `inMemoryPropositions`. DICE revision: `LlmPropositionReviser` in `longTermLearning`.
