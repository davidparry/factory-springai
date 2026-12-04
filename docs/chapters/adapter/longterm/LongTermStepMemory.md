# LongTermStepMemory

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/LongTermStepMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/LongTermStepMemory.java).

## The type

Gives a step's prompt what its pack's `long-term` block reads, as a DICE `Memory` over the first context the run draws on: the most important propositions listed up front and, when the block asks for it, DICE's memory tool, which searches the rest by meaning and by words. A pack without the block, or a run on no context, reads nothing.

Public surface:

- `LongTermStepMemory(PropositionRepository repository, int searchLimit)`
- `PromptRunner remember(PromptRunner runner, AgentPack pack, OperationContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `LongTermStepMemory`: `OperationContext` in `remember`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `LongTermStepMemory`: `PromptRunner` in `remember`.
- **DICE Memory.** What a step reads from long-term memory, over the run's first context. LongTermStepMemory builds one from a pack's long-term block: its eager query puts the most important propositions in the prompt, and with search-tool on, the model may also search the rest with DICE's memory tool. In `LongTermStepMemory`: `Memory` in `remember` and `memory`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `LongTermStepMemory`: `PropositionQuery` in `memory`; `PropositionRepository` in `repository` and the constructor.

## Training

1. What is `LongTermStepMemory` responsible for?
2. Which methods does `LongTermStepMemory` expose?
3. Which project types use `LongTermStepMemory`?
4. Which Embabel pieces does `LongTermStepMemory` use, and where?

### Answers

1. Gives a step's prompt what its pack's `long-term` block reads, as a DICE `Memory` over the first context the run draws on: the most important propositions listed up front and, when the block asks for it, DICE's memory tool, which searches the rest by meaning and by words.
2. `remember`.
3. [LongTermConfig](../../config/LongTermConfig.md).
4. Embabel operation context: `OperationContext` in `remember`. Embabel prompt runner: `PromptRunner` in `remember`. DICE Memory: `Memory` in `remember` and `memory`. DICE proposition repository: `PropositionQuery` in `memory`; `PropositionRepository` in `repository` and the constructor.
