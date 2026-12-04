# SpendGuardRail

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendGuardRail.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendGuardRail.java).

## The type

Embabel's budget guardrail on one role's calls: it refuses a call, before it is sent, when the model the role would get has used up a spend budget. The role gets such a model only once every one of its models has used one up. Spend is counted after each call returns, so the call that crosses a limit is paid for and the one after it is refused.

Public surface:

- `String NAME = "SpendGuardRail"`: The name Embabel reports a refusal under.
- `SpendGuardRail(FactoryRoleResolver resolver, String role)`
- `String getName()`
- `String getDescription()`
- `ValidationResult validate(String input, Blackboard blackboard)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel guardrails.** Checks Embabel runs on a call before sending it. A UserInputGuardRail validates the prompt into a ValidationResult, and a CRITICAL ValidationError refuses the call with a GuardRailViolationException. SpendGuardRail refuses a call once every model its role may use is over a spend budget, TokenBudgetGuardRail one larger than the chosen model's window, and StepFailures reads those refusals as budget and context-budget. In `SpendGuardRail`: `UserInputGuardRail`, which `SpendGuardRail` implements; `ValidationError`, `ValidationResult` and `ValidationSeverity` in `validate`.
- **Embabel blackboard.** A process's working memory: the typed objects its actions take and return, oldest first. last reads the newest object of a type, objectsOfType reads them all, and a hidden object stays out of what the planner and the actions see. A run's blackboard holds its requirements, people's answers and decisions, each step's tries and output, and its stage, and the factory reads a run's state from it rather than from tables of its own. In `SpendGuardRail`: `Blackboard` in `validate`.

## Training

1. What is `SpendGuardRail` responsible for?
2. Which methods does `SpendGuardRail` expose?
3. Which project types use `SpendGuardRail`?
4. Which Embabel pieces does `SpendGuardRail` use, and where?

### Answers

1. Embabel's budget guardrail on one role's calls: it refuses a call, before it is sent, when the model the role would get has used up a spend budget.
2. `getName`, `getDescription`, `validate`.
3. [RoleStepModels](RoleStepModels.md).
4. Embabel guardrails: `UserInputGuardRail`, which `SpendGuardRail` implements; `ValidationError`, `ValidationResult` and `ValidationSeverity` in `validate`. Embabel blackboard: `Blackboard` in `validate`.
