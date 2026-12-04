# FreshAi

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/FreshAi.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/FreshAi.java).

## The type

Embabel's `Ai`, taken afresh for every call. Each `Ai` Spring hands out runs its calls in a process of its own, which keeps every call it makes; a DICE component that lives as long as the application would otherwise hold one process's calls forever.

Public surface:

- `FreshAi(Supplier<Ai> ais)`
- `EmbeddingService withEmbeddingService(ModelSelectionCriteria criteria)`
- `PromptRunner withLlm(LlmOptions llm)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `FreshAi`: `Ai`, which `FreshAi` implements, and in `ais` and the constructor; `PromptRunner` and `LlmOptions` in `withLlm`.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `FreshAi`: `EmbeddingService` in `withEmbeddingService`.
- **Embabel roles.** How a call's role becomes a model. Embabel asks the RoleResolver on every call, and FactoryRoleResolver answers a step's role, its agent's id, with the first of the agent's models that is neither cooling down nor over a spend budget, as a RoleResolution naming the LlmService and its options; so when a try fails and the action runs again, the next try reaches the next model. A ModelSelectionCriteria names a model directly, as FreshAi and LongTermEmbeddings do. In `FreshAi`: `ModelSelectionCriteria` in `withEmbeddingService`.

## Training

1. What is `FreshAi` responsible for?
2. Which methods does `FreshAi` expose?
3. Which project types use `FreshAi`?
4. Which Embabel pieces does `FreshAi` use, and where?

### Answers

1. Embabel's `Ai`, taken afresh for every call.
2. `withEmbeddingService`, `withLlm`.
3. [LongTermConfig](../../config/LongTermConfig.md).
4. Embabel prompt runner: `Ai`, which `FreshAi` implements, and in `ais` and the constructor; `PromptRunner` and `LlmOptions` in `withLlm`. Embabel embeddings: `EmbeddingService` in `withEmbeddingService`. Embabel roles: `ModelSelectionCriteria` in `withEmbeddingService`.
