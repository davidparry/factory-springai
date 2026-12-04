# RoleStepModels

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/RoleStepModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/RoleStepModels.java).

## The type

Sends each step to its agent's role, which `FactoryRoleResolver` answers, under the agent's id so its calls count against the agent's budgets. A call to a model that has used up a spend budget, which the role gets only when all of its models have, fails before it is sent, and so does a prompt larger than the chosen model's `max-prompt-tokens` or its Ollama window less its reply. Whether the role has a model left to try is the resolver's answer without its last resort.

Public surface:

- `RoleStepModels(FactoryRoleResolver resolver, TokenCountEstimator<String> estimator)`
- `PromptRunner prompt(OperationContext context, AgentPack pack)`
- `Optional<String> available(AgentPack pack)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `RoleStepModels`: `OperationContext` in `prompt`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `RoleStepModels`: `PromptRunner` in `prompt`.
- **Embabel guardrails.** Checks Embabel runs on a call before sending it. A UserInputGuardRail validates the prompt into a ValidationResult, and a CRITICAL ValidationError refuses the call with a GuardRailViolationException. SpendGuardRail refuses a call once every model its role may use is over a spend budget, TokenBudgetGuardRail one larger than the chosen model's window, and StepFailures reads those refusals as budget and context-budget. In `RoleStepModels`: `TokenBudgetGuardRail` and `ValidationSeverity` in `prompt`.
- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `RoleStepModels`: `TokenCountEstimator` in `estimator` and the constructor.

## Training

1. What is `RoleStepModels` responsible for?
2. Which methods does `RoleStepModels` expose?
3. Which project types use `RoleStepModels`?
4. Which Embabel pieces does `RoleStepModels` use, and where?

### Answers

1. Sends each step to its agent's role, which `FactoryRoleResolver` answers, under the agent's id so its calls count against the agent's budgets.
2. `prompt`, `available`.
3. [LlmConfig](../../config/LlmConfig.md).
4. Embabel operation context: `OperationContext` in `prompt`. Embabel prompt runner: `PromptRunner` in `prompt`. Embabel guardrails: `TokenBudgetGuardRail` and `ValidationSeverity` in `prompt`. Embabel model services: `TokenCountEstimator` in `estimator` and the constructor.
